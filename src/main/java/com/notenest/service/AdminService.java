package com.notenest.service;

import com.notenest.dto.admin.AdminStatsResponse;
import com.notenest.dto.auth.UserResponse;
import com.notenest.dto.note.NoteResponse;
import com.notenest.dto.note.PagedResponse;
import com.notenest.entity.Note;
import com.notenest.entity.User;
import com.notenest.entity.enums.NoteStatus;
import com.notenest.entity.enums.RequestStatus;
import com.notenest.entity.enums.Role;
import com.notenest.exception.ResourceNotFoundException;
import com.notenest.repository.*;
import com.notenest.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final NoteRepository noteRepository;
    private final SubjectRepository subjectRepository;
    private final DownloadRepository downloadRepository;
    private final NoteRequestRepository noteRequestRepository;
    private final FileStorageService fileStorageService;

    public AdminService(UserRepository userRepository,
                        NoteRepository noteRepository,
                        SubjectRepository subjectRepository,
                        DownloadRepository downloadRepository,
                        NoteRequestRepository noteRequestRepository,
                        FileStorageService fileStorageService) {
        this.userRepository = userRepository;
        this.noteRepository = noteRepository;
        this.subjectRepository = subjectRepository;
        this.downloadRepository = downloadRepository;
        this.noteRequestRepository = noteRequestRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional(readOnly = true)
    public AdminStatsResponse getStats() {
        return new AdminStatsResponse(
                userRepository.count(),
                userRepository.countByActiveTrue(),
                userRepository.countByRole(Role.STUDENT),
                noteRepository.count(),
                noteRepository.countByStatus(NoteStatus.ACTIVE),
                noteRepository.countByStatus(NoteStatus.HIDDEN),
                subjectRepository.count(),
                downloadRepository.count(),
                noteRequestRepository.countByStatus(RequestStatus.OPEN)
        );
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        return userRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    @Transactional
    public UserResponse updateUserStatus(Long userId, boolean active, CustomUserDetails adminPrincipal) {
        if (userId.equals(adminPrincipal.getId()) && !active) {
            throw new IllegalArgumentException("You cannot deactivate your own admin account.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        user.setActive(active);
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public PagedResponse<NoteResponse> listAllNotes(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<Note> result = noteRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(safePage, safeSize));
        List<NoteResponse> items = result.getContent().stream().map(NoteResponse::from).toList();
        return new PagedResponse<>(items, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public NoteResponse updateNoteStatus(Long noteId, NoteStatus status) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new ResourceNotFoundException("Note not found."));
        note.setStatus(status);
        return NoteResponse.from(noteRepository.save(note));
    }

    @Transactional
    public void deleteNote(Long noteId) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new ResourceNotFoundException("Note not found."));
        String storedFilename = note.getStoredFilename();
        noteRepository.delete(note);
        fileStorageService.deleteQuietly(storedFilename);
    }
}
