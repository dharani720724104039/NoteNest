package com.notenest.controller;

import com.notenest.dto.admin.AdminStatsResponse;
import com.notenest.dto.auth.UserResponse;
import com.notenest.dto.note.NoteResponse;
import com.notenest.dto.note.PagedResponse;
import com.notenest.entity.enums.NoteStatus;
import com.notenest.security.CustomUserDetails;
import com.notenest.service.AdminService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Admin-only management APIs. Protected by both SecurityConfig (/api/admin/**)
 * and @PreAuthorize("hasRole('ADMIN')").
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/stats")
    public AdminStatsResponse stats() {
        return adminService.getStats();
    }

    @GetMapping("/users")
    public List<UserResponse> users() {
        return adminService.listUsers();
    }

    @PatchMapping("/users/{id}/status")
    public UserResponse toggleUserStatus(@PathVariable Long id,
                                         @RequestParam boolean active,
                                         @AuthenticationPrincipal CustomUserDetails admin) {
        return adminService.updateUserStatus(id, active, admin);
    }

    @GetMapping("/notes")
    public PagedResponse<NoteResponse> notes(@RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return adminService.listAllNotes(page, size);
    }

    @PatchMapping("/notes/{id}/status")
    public NoteResponse updateNoteStatus(@PathVariable Long id, @RequestParam NoteStatus status) {
        return adminService.updateNoteStatus(id, status);
    }

    @DeleteMapping("/notes/{id}")
    public Map<String, String> deleteNote(@PathVariable Long id) {
        adminService.deleteNote(id);
        return Map.of("message", "Note deleted by administrator.");
    }
}
