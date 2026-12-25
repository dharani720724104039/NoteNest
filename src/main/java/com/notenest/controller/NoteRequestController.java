package com.notenest.controller;

import com.notenest.dto.request.NoteRequestCreateDto;
import com.notenest.dto.request.NoteRequestResponse;
import com.notenest.entity.enums.RequestStatus;
import com.notenest.security.CustomUserDetails;
import com.notenest.service.NoteRequestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/requests")
public class NoteRequestController {

    private final NoteRequestService noteRequestService;

    public NoteRequestController(NoteRequestService noteRequestService) {
        this.noteRequestService = noteRequestService;
    }

    @PostMapping
    public ResponseEntity<NoteRequestResponse> create(@Valid @RequestBody NoteRequestCreateDto dto,
                                                      @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(noteRequestService.create(dto, principal));
    }

    @GetMapping
    public List<NoteRequestResponse> list(@RequestParam(required = false) RequestStatus status,
                                          @RequestParam(required = false) Long subjectId,
                                          @RequestParam(required = false) Integer semester) {
        return noteRequestService.filter(status, subjectId, semester);
    }

    @GetMapping("/mine")
    public List<NoteRequestResponse> mine(@AuthenticationPrincipal CustomUserDetails principal) {
        return noteRequestService.getMine(principal);
    }

    @PostMapping("/{id}/fulfill")
    public NoteRequestResponse fulfill(@PathVariable Long id,
                                       @RequestParam Long noteId,
                                       @AuthenticationPrincipal CustomUserDetails principal) {
        return noteRequestService.fulfill(id, noteId, principal);
    }

    @PostMapping("/{id}/close")
    public NoteRequestResponse close(@PathVariable Long id,
                                     @AuthenticationPrincipal CustomUserDetails principal) {
        return noteRequestService.close(id, principal);
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable Long id,
                                      @AuthenticationPrincipal CustomUserDetails principal) {
        noteRequestService.delete(id, principal);
        return Map.of("message", "Request deleted successfully.");
    }
}
