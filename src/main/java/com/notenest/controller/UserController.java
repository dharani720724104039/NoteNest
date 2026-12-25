package com.notenest.controller;

import com.notenest.dto.auth.UserResponse;
import com.notenest.dto.note.NoteResponse;
import com.notenest.dto.user.DownloadHistoryResponse;
import com.notenest.dto.user.LeaderboardEntryResponse;
import com.notenest.dto.user.ProfileUpdateRequest;
import com.notenest.security.CustomUserDetails;
import com.notenest.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Self-service profile APIs (/api/users/me/**) strictly scoped to the logged-in user,
 * plus the privacy-safe leaderboard (no emails or password hashes).
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserResponse myProfile(@AuthenticationPrincipal CustomUserDetails principal) {
        return userService.getMyProfile(principal);
    }

    @PutMapping("/me")
    public UserResponse updateProfile(@Valid @RequestBody ProfileUpdateRequest request,
                                      @AuthenticationPrincipal CustomUserDetails principal) {
        return userService.updateMyProfile(request, principal);
    }

    @GetMapping("/me/notes")
    public List<NoteResponse> myNotes(@AuthenticationPrincipal CustomUserDetails principal) {
        return userService.getMyUploads(principal);
    }

    @GetMapping("/me/downloads")
    public List<DownloadHistoryResponse> myDownloads(
            @RequestParam(defaultValue = "20") int limit,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return userService.getMyDownloads(principal, limit);
    }

    @GetMapping("/leaderboard")
    public List<LeaderboardEntryResponse> leaderboard() {
        return userService.getLeaderboard();
    }
}
