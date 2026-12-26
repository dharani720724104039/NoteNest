package com.notenest.service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import com.notenest.dto.note.DuplicateNoteResponse;
import com.notenest.dto.note.NoteResponse;
import com.notenest.dto.note.PagedResponse;
import com.notenest.entity.Download;
import com.notenest.entity.Note;
import com.notenest.entity.Subject;
import com.notenest.entity.User;
import com.notenest.entity.enums.NoteStatus;
import com.notenest.entity.enums.NoteType;
import com.notenest.entity.enums.Role;
import com.notenest.exception.DuplicateFileException;
import com.notenest.exception.ResourceNotFoundException;
import com.notenest.repository.DownloadRepository;
import com.notenest.repository.NoteRepository;
import com.notenest.repository.NoteRequestRepository;
import com.notenest.repository.RatingRepository;
import com.notenest.repository.UserRepository;
import com.notenest.security.CustomUserDetails;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class NoteService {

    public static final int POINTS_UPLOAD = 10;
    public static final int POINTS_UNIQUE_DOWNLOAD = 2;

    private final NoteRepository noteRepository;
    private final SubjectService subjectService;
    private final UserRepository userRepository;
    private final DownloadRepository downloadRepository;
    private final RatingRepository ratingRepository;
    private final NoteRequestRepository noteRequestRepository;
    private final FileStorageService fileStorageService;

    public NoteService(NoteRepository noteRepository,
                       SubjectService subjectService,
                       UserRepository userRepository,
                       DownloadRepository downloadRepository,
                       RatingRepository ratingRepository,
                       NoteRequestRepository noteRequestRepository,
                       FileStorageService fileStorageService) {
        this.noteRepository = noteRepository;
        this.subjectService = subjectService;
        this.userRepository = userRepository;
        this.downloadRepository = downloadRepository;
        this.ratingRepository = ratingRepository;
        this.noteRequestRepository = noteRequestRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    public NoteResponse uploadNote(MultipartFile file,
                                   String title,
                                   String topic,
                                   String description,
                                   int semester,
                                   Long subjectId,
                                   String customSubjectName,
                                   NoteType noteType,
                                   CustomUserDetails principal) {
        if (title == null || title.trim().length() < 3 || title.trim().length() > 160) {
            throw new IllegalArgumentException("Title must be between 3 and 160 characters.");
        }
        if (topic == null || topic.trim().length() < 2 || topic.trim().length() > 160) {
            throw new IllegalArgumentException("Topic must be between 2 and 160 characters.");
        }
        if (semester < 1 || semester > 8) {
            throw new IllegalArgumentException("Semester must be between 1 and 8.");
        }
        if (description != null && description.trim().length() > 2000) {
            throw new IllegalArgumentException("Description must be 2000 characters or fewer.");
        }

        // Validate subject choice early (without creating a custom subject row yet)
        boolean hasCustomSubject = customSubjectName != null && !customSubjectName.isBlank();
        if (!hasCustomSubject && subjectId == null) {
            throw new IllegalArgumentException("Please select a subject or choose 'Other' to enter one.");
        }
        String validatedCustomName = hasCustomSubject
                ? subjectService.validateCustomSubjectName(customSubjectName)
                : null;

        User uploader = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Uploader account not found."));

        // 1. Validate size (<=10MB), extension, magic bytes, and compute SHA-256 BEFORE saving
        FileStorageService.ValidatedFile validated = fileStorageService.validateAndHash(file);

        // 2. Check for duplicate file hash in database (prevents orphan custom subjects too!)
        Optional<Note> existing = noteRepository.findByFileHash(validated.fileHash());
        if (existing.isPresent()) {
            throw new DuplicateFileException(
                    "This exact file has already been uploaded to NoteNest.",
                    DuplicateNoteResponse.from(existing.get())
            );
        }

        // 3. Resolve existing subject or safely reuse/create custom subject
        Subject subject = subjectService.resolveSubject(
                subjectId, validatedCustomName, semester, uploader.getDepartment()
        );

        // 4. Save file safely outside static folder using UUID name
        FileStorageService.StoredFile stored = fileStorageService.save(validated);

        try {
            Note note = new Note();
            note.setTitle(title.trim());
            note.setTopic(topic.trim());
            note.setDescription(description != null && !description.isBlank() ? description.trim() : null);
            note.setSemester(semester);
            note.setSubject(subject);
            note.setUploader(uploader);
            note.setNoteType(noteType != null ? noteType : inferNoteType(validated.mimeType()));
            note.setOriginalFilename(validated.originalFilename());
            note.setStoredFilename(stored.storedFilename());
            note.setFilePath(stored.relativePath());
            note.setMimeType(validated.mimeType());
            note.setFileSize(validated.fileSize());
            note.setFileHash(validated.fileHash());
            note.setAverageRating(BigDecimal.ZERO.setScale(2));
            note.setStatus(NoteStatus.ACTIVE);

            Note saved = noteRepository.saveAndFlush(note);

            // 5. Award +10 contribution points for uploading a unique note
            uploader.addContributionPoints(POINTS_UPLOAD);
            userRepository.saveAndFlush(uploader);

            return NoteResponse.from(saved);
        } catch (RuntimeException ex) {
            // Avoid orphan files on disk if database save fails
            fileStorageService.deleteQuietly(stored.storedFilename());
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> getRecentNotes(int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        return noteRepository.findByStatusOrderByCreatedAtDesc(NoteStatus.ACTIVE, PageRequest.of(0, safeLimit))
                .getContent()
                .stream()
                .map(NoteResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PagedResponse<NoteResponse> searchNotes(Long subjectId,
                                                   Integer semester,
                                                   NoteType noteType,
                                                   String keyword,
                                                   int page,
                                                   int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        String cleanKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();

        Page<Note> result = noteRepository.searchNotes(
                NoteStatus.ACTIVE,
                subjectId,
                semester,
                noteType,
                cleanKeyword,
                PageRequest.of(safePage, safeSize)
        );

        List<NoteResponse> items = result.getContent().stream().map(NoteResponse::from).toList();
        return new PagedResponse<>(items, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public NoteResponse getNoteDetails(Long noteId, CustomUserDetails principal) {
        Note note = findAccessibleNote(noteId, principal);
        return NoteResponse.from(note);
    }

    @Transactional(readOnly = true)
    public FileDownloadPayload getFileForPreview(Long noteId, CustomUserDetails principal) {
        Note note = findAccessibleNote(noteId, principal);
        Resource resource = fileStorageService.loadAsResource(note.getStoredFilename());
        return new FileDownloadPayload(resource, note.getOriginalFilename(), note.getMimeType(), note.getFileSize());
    }

    /**
     * Streams a note file as an attachment download.
     * Awards +2 contribution points to the uploader ONLY ONCE per unique student downloading
     * someone else's note (prevents self-downloads and repeated downloads from farming points).
     */
    @Transactional
    public FileDownloadPayload downloadNote(Long noteId, CustomUserDetails principal) {
        Note note = findAccessibleNote(noteId, principal);
        Resource resource = fileStorageService.loadAsResource(note.getStoredFilename());

        User downloader = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        boolean isOwner = note.getUploader().getId().equals(downloader.getId());
        boolean alreadyDownloadedByUser = downloadRepository.existsByNoteIdAndUserId(note.getId(), downloader.getId());

        // Record download event and increment total download count
        downloadRepository.save(new Download(note, downloader));
        note.incrementDownloadCount();
        noteRepository.save(note);

        // Award +2 points ONLY if another user downloads this note for the FIRST time
        if (!isOwner && !alreadyDownloadedByUser) {
            User uploader = note.getUploader();
            uploader.addContributionPoints(POINTS_UNIQUE_DOWNLOAD);
            userRepository.save(uploader);
        }

        return new FileDownloadPayload(resource, note.getOriginalFilename(), note.getMimeType(), note.getFileSize());
    }

    @Transactional
    public void deleteNote(Long noteId, CustomUserDetails principal) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new ResourceNotFoundException("Note not found."));

        boolean isOwner = note.getUploader().getId().equals(principal.getId());
        boolean isAdmin = principal.getRole() == Role.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("You can only delete your own notes.");
        }

        deleteNoteInternal(note);
    }

    /**
     * Admin-privileged note deletion (called by AdminService).
     * Uses the exact same foreign-key cleanup and post-commit storage deletion.
     */
    @Transactional
    public void deleteNoteAsAdmin(Long noteId) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new ResourceNotFoundException("Note not found."));
        deleteNoteInternal(note);
    }

    private void deleteNoteInternal(Note note) {
        Long noteId = note.getId();
        String storedFilename = note.getStoredFilename();

        // 1. Unlink any note_requests referencing this note (and reopen fulfilled ones)
        noteRequestRepository.reopenAndUnlinkFulfilledNote(noteId);
        noteRequestRepository.clearFulfilledNoteByNoteId(noteId);

        // 2. Delete download history rows referencing this note
        downloadRepository.deleteByNoteId(noteId);

        // 3. Delete rating rows referencing this note
        ratingRepository.deleteByNoteId(noteId);

        // 4. Delete the note itself (by ID since bulk @Modifying queries cleared the persistence context)
        noteRepository.deleteById(noteId);
        noteRepository.flush();

        // 5. Delete stored file ONLY after the database transaction commits
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            fileStorageService.deleteQuietly(storedFilename);
                        }
                    }
            );
        } else {
            fileStorageService.deleteQuietly(storedFilename);
        }
    }

    /**
     * Ensures HIDDEN notes are invisible to other students (returns 404 to avoid leaking existence).
     */
    private Note findAccessibleNote(Long noteId, CustomUserDetails principal) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new ResourceNotFoundException("Note not found."));
        if (note.getStatus() == NoteStatus.HIDDEN) {
            boolean isOwner = note.getUploader().getId().equals(principal.getId());
            boolean isAdmin = principal.getRole() == Role.ADMIN;
            if (!isOwner && !isAdmin) {
                throw new ResourceNotFoundException("Note not found.");
            }
        }
        return note;
    }

    private NoteType inferNoteType(String mimeType) {
        return "application/pdf".equals(mimeType) ? NoteType.PDF : NoteType.HANDWRITTEN;
    }

    public record FileDownloadPayload(Resource resource, String originalFilename, String mimeType, long fileSize) {
    }
}
