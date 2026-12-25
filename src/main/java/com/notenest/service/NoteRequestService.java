package com.notenest.service;

import com.notenest.dto.request.NoteRequestCreateDto;
import com.notenest.dto.request.NoteRequestResponse;
import com.notenest.entity.Note;
import com.notenest.entity.NoteRequest;
import com.notenest.entity.Subject;
import com.notenest.entity.User;
import com.notenest.entity.enums.NoteStatus;
import com.notenest.entity.enums.RequestStatus;
import com.notenest.entity.enums.Role;
import com.notenest.exception.ResourceNotFoundException;
import com.notenest.repository.NoteRepository;
import com.notenest.repository.NoteRequestRepository;
import com.notenest.repository.UserRepository;
import com.notenest.security.CustomUserDetails;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NoteRequestService {

    public static final int POINTS_FULFILL_REQUEST = 5;

    private final NoteRequestRepository noteRequestRepository;
    private final SubjectService subjectService;
    private final NoteRepository noteRepository;
    private final UserRepository userRepository;

    public NoteRequestService(NoteRequestRepository noteRequestRepository,
                              SubjectService subjectService,
                              NoteRepository noteRepository,
                              UserRepository userRepository) {
        this.noteRequestRepository = noteRequestRepository;
        this.subjectService = subjectService;
        this.noteRepository = noteRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public NoteRequestResponse create(NoteRequestCreateDto dto, CustomUserDetails principal) {
        User requester = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        Subject subject = subjectService.resolveSubject(
                dto.getSubjectId(), dto.getCustomSubjectName(), dto.getSemester(), requester.getDepartment()
        );

        NoteRequest req = new NoteRequest();
        req.setRequester(requester);
        req.setSubject(subject);
        req.setTitle(dto.getTitle().trim());
        req.setTopic(dto.getTopic().trim());
        req.setSemester(dto.getSemester());
        req.setDescription(dto.getDescription() != null && !dto.getDescription().isBlank()
                ? dto.getDescription().trim() : null);
        req.setStatus(RequestStatus.OPEN);

        return NoteRequestResponse.from(noteRequestRepository.save(req));
    }

    @Transactional(readOnly = true)
    public List<NoteRequestResponse> filter(RequestStatus status, Long subjectId, Integer semester) {
        return noteRequestRepository.filterRequests(status, subjectId, semester)
                .stream()
                .map(NoteRequestResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NoteRequestResponse> getMine(CustomUserDetails principal) {
        return noteRequestRepository.findByRequesterIdOrderByCreatedAtDesc(principal.getId())
                .stream()
                .map(NoteRequestResponse::from)
                .toList();
    }

    @Transactional
    public NoteRequestResponse fulfill(Long requestId, Long noteId, CustomUserDetails principal) {
        NoteRequest req = noteRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Note request not found."));
        if (req.getStatus() != RequestStatus.OPEN) {
            throw new IllegalArgumentException("Only OPEN requests can be fulfilled.");
        }

        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new ResourceNotFoundException("Selected note was not found."));
        if (note.getStatus() != NoteStatus.ACTIVE) {
            throw new IllegalArgumentException("Only active notes can fulfill a request.");
        }

        boolean isNoteOwner = note.getUploader().getId().equals(principal.getId());
        boolean isAdmin = principal.getRole() == Role.ADMIN;
        if (!isNoteOwner && !isAdmin) {
            throw new AccessDeniedException("You can only fulfill a request using your own uploaded note.");
        }

        req.setFulfilledNote(note);
        req.setStatus(RequestStatus.FULFILLED);
        NoteRequest saved = noteRequestRepository.save(req);

        // Award +5 bonus points if fulfilling someone else's request
        if (!req.getRequester().getId().equals(note.getUploader().getId())) {
            User uploader = note.getUploader();
            uploader.addContributionPoints(POINTS_FULFILL_REQUEST);
            userRepository.save(uploader);
        }

        return NoteRequestResponse.from(saved);
    }

    @Transactional
    public NoteRequestResponse close(Long requestId, CustomUserDetails principal) {
        NoteRequest req = noteRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Note request not found."));

        boolean isOwner = req.getRequester().getId().equals(principal.getId());
        boolean isAdmin = principal.getRole() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("You can only close your own request.");
        }
        if (req.getStatus() == RequestStatus.FULFILLED) {
            throw new IllegalArgumentException("A fulfilled request cannot be closed.");
        }

        req.setStatus(RequestStatus.CLOSED);
        return NoteRequestResponse.from(noteRequestRepository.save(req));
    }

    @Transactional
    public void delete(Long requestId, CustomUserDetails principal) {
        NoteRequest req = noteRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Note request not found."));

        boolean isOwner = req.getRequester().getId().equals(principal.getId());
        boolean isAdmin = principal.getRole() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("You can only delete your own request.");
        }

        noteRequestRepository.delete(req);
    }
}
