package com.notenest.controller;

import com.notenest.dto.note.NoteResponse;
import com.notenest.dto.note.PagedResponse;
import com.notenest.entity.enums.NoteType;
import com.notenest.security.CustomUserDetails;
import com.notenest.service.NoteService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Protected endpoints for uploading, searching, previewing, downloading, and deleting notes.
 * All endpoints under /api/notes require an authenticated session.
 */
@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<NoteResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam("topic") String topic,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam("semester") int semester,
            @RequestParam(value = "subjectId", required = false) Long subjectId,
            @RequestParam(value = "customSubjectName", required = false) String customSubjectName,
            @RequestParam(value = "noteType", required = false) NoteType noteType,
            @AuthenticationPrincipal CustomUserDetails principal) {
        NoteResponse created = noteService.uploadNote(
                file, title, topic, description, semester, subjectId, customSubjectName, noteType, principal
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/recent")
    public List<NoteResponse> recent(@RequestParam(defaultValue = "12") int limit) {
        return noteService.getRecentNotes(limit);
    }

    @GetMapping
    public PagedResponse<NoteResponse> search(
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) NoteType noteType,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return noteService.searchNotes(subjectId, semester, noteType, keyword, page, size);
    }

    @GetMapping("/{id}")
    public NoteResponse getById(@PathVariable Long id,
                                @AuthenticationPrincipal CustomUserDetails principal) {
        return noteService.getNoteDetails(id, principal);
    }

    @GetMapping("/{id}/preview")
    public ResponseEntity<Resource> preview(@PathVariable Long id,
                                            @AuthenticationPrincipal CustomUserDetails principal) {
        NoteService.FileDownloadPayload payload = noteService.getFileForPreview(id, principal);
        ContentDisposition disposition = ContentDisposition.inline()
                .filename(payload.originalFilename(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(payload.mimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .contentLength(payload.fileSize())
                .body(payload.resource());
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id,
                                             @AuthenticationPrincipal CustomUserDetails principal) {
        NoteService.FileDownloadPayload payload = noteService.downloadNote(id, principal);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(payload.originalFilename(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(payload.mimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .contentLength(payload.fileSize())
                .body(payload.resource());
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable Long id,
                                      @AuthenticationPrincipal CustomUserDetails principal) {
        noteService.deleteNote(id, principal);
        return Map.of("message", "Note deleted successfully.");
    }
}
