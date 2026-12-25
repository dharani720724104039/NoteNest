package com.notenest.controller;

import com.notenest.dto.rating.RatingRequest;
import com.notenest.dto.rating.RatingResponse;
import com.notenest.security.CustomUserDetails;
import com.notenest.service.RatingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notes/{noteId}/ratings")
public class RatingController {

    private final RatingService ratingService;

    public RatingController(RatingService ratingService) {
        this.ratingService = ratingService;
    }

    @GetMapping
    public List<RatingResponse> list(@PathVariable Long noteId,
                                     @AuthenticationPrincipal CustomUserDetails principal) {
        return ratingService.getRatingsForNote(noteId, principal);
    }

    @PostMapping
    public ResponseEntity<RatingResponse> rate(@PathVariable Long noteId,
                                               @Valid @RequestBody RatingRequest request,
                                               @AuthenticationPrincipal CustomUserDetails principal) {
        RatingResponse saved = ratingService.submitOrUpdateRating(noteId, request, principal);
        return ResponseEntity.status(HttpStatus.OK).body(saved);
    }

    @DeleteMapping("/{ratingId}")
    public Map<String, String> delete(@PathVariable Long noteId,
                                      @PathVariable Long ratingId,
                                      @AuthenticationPrincipal CustomUserDetails principal) {
        ratingService.deleteRating(noteId, ratingId, principal);
        return Map.of("message", "Review deleted successfully.");
    }
}
