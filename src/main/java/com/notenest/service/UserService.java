package com.notenest.service;

import com.notenest.dto.auth.UserResponse;
import com.notenest.dto.note.NoteResponse;
import com.notenest.dto.user.DownloadHistoryResponse;
import com.notenest.dto.user.LeaderboardEntryResponse;
import com.notenest.dto.user.ProfileUpdateRequest;
import com.notenest.entity.User;
import com.notenest.entity.enums.Role;
import com.notenest.exception.ResourceNotFoundException;
import com.notenest.repository.DownloadRepository;
import com.notenest.repository.NoteRepository;
import com.notenest.repository.UserRepository;
import com.notenest.security.CustomUserDetails;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final NoteRepository noteRepository;
    private final DownloadRepository downloadRepository;

    public UserService(UserRepository userRepository,
                       NoteRepository noteRepository,
                       DownloadRepository downloadRepository) {
        this.userRepository = userRepository;
        this.noteRepository = noteRepository;
        this.downloadRepository = downloadRepository;
    }

    @Transactional(readOnly = true)
    public UserResponse getMyProfile(CustomUserDetails principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateMyProfile(ProfileUpdateRequest request, CustomUserDetails principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        user.setFullName(request.getFullName().trim());
        user.setDepartment(request.getDepartment().trim());
        user.setSemester(request.getSemester());
        user.setBio(request.getBio() != null && !request.getBio().isBlank() ? request.getBio().trim() : null);
        // Never allow updating role, email, contributionScore, or active status here
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> getMyUploads(CustomUserDetails principal) {
        return noteRepository.findByUploaderIdOrderByCreatedAtDesc(principal.getId())
                .stream()
                .map(NoteResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DownloadHistoryResponse> getMyDownloads(CustomUserDetails principal, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        return downloadRepository.findByUserIdOrderByDownloadedAtDesc(
                        principal.getId(), PageRequest.of(0, safeLimit))
                .getContent()
                .stream()
                .map(DownloadHistoryResponse::from)
                .toList();
    }

    /**
     * Public-safe leaderboard (never exposes emails or password hashes).
     */
    @Transactional(readOnly = true)
    public List<LeaderboardEntryResponse> getLeaderboard() {
        List<User> topStudents = userRepository
                .findTop10ByRoleAndActiveTrueOrderByContributionScoreDesc(Role.STUDENT);

        List<LeaderboardEntryResponse> entries = new ArrayList<>();
        int rank = 1;
        for (User student : topStudents) {
            long uploads = noteRepository.countByUploaderId(student.getId());
            entries.add(new LeaderboardEntryResponse(
                    rank++,
                    student.getId(),
                    student.getFullName(),
                    student.getDepartment(),
                    student.getSemester(),
                    student.getContributionScore(),
                    uploads
            ));
        }
        return entries;
    }
}
