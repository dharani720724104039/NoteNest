package com.notenest.service;

import com.notenest.dto.rating.RatingRequest;
import com.notenest.dto.rating.RatingResponse;
import com.notenest.entity.Note;
import com.notenest.entity.Rating;
import com.notenest.entity.User;
import com.notenest.entity.enums.NoteStatus;
import com.notenest.entity.enums.Role;
import com.notenest.exception.ResourceNotFoundException;
import com.notenest.repository.NoteRepository;
import com.notenest.repository.RatingRepository;
import com.notenest.repository.UserRepository;
import com.notenest.security.CustomUserDetails;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

@Service
public class RatingService {

    public static final int POINTS_NEW_RATING = 3;

    private final RatingRepository ratingRepository;
    private final NoteRepository noteRepository;
    private final UserRepository userRepository;

    public RatingService(RatingRepository ratingRepository,
                         NoteRepository noteRepository,
                         UserRepository userRepository) {
        this.ratingRepository = ratingRepository;
        this.noteRepository = noteRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<RatingResponse> getRatingsForNote(Long noteId, CustomUserDetails principal) {
        Note note = findAccessibleNote(noteId, principal);
        return ratingRepository.findByNoteIdOrderByUpdatedAtDesc(note.getId())
                .stream()
                .map(RatingResponse::from)
                .toList();
    }

    @Transactional
    public RatingResponse submitOrUpdateRating(Long noteId, RatingRequest request, CustomUserDetails principal) {
        Note note = findAccessibleNote(noteId, principal);

        // Strictly prevent students from rating their own uploaded notes
        if (note.getUploader().getId().equals(principal.getId())) {
            throw new IllegalArgumentException("You cannot rate your own note.");
        }

        User reviewer = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        Optional<Rating> existingOpt = ratingRepository.findByNoteIdAndUserId(noteId, reviewer.getId());
        boolean isNewRating = existingOpt.isEmpty();

        Rating rating = existingOpt.orElseGet(() -> {
            Rating r = new Rating();
            r.setNote(note);
            r.setUser(reviewer);
            return r;
        });

        rating.setStars(request.getStars());
        rating.setReviewText(request.getReviewText() != null && !request.getReviewText().isBlank()
                ? request.getReviewText().trim()
                : null);

        Rating saved = ratingRepository.saveAndFlush(rating);

        // Recalculate note's cached rating stats
        recalculateNoteStats(note);

        // Award +3 contribution points to uploader ONLY when a brand-new rating is submitted
        if (isNewRating) {
            User uploader = note.getUploader();
            uploader.addContributionPoints(POINTS_NEW_RATING);
            userRepository.save(uploader);
        }

        return RatingResponse.from(saved);
    }

    @Transactional
    public void deleteRating(Long noteId, Long ratingId, CustomUserDetails principal) {
        Rating rating = ratingRepository.findById(ratingId)
                .orElseThrow(() -> new ResourceNotFoundException("Rating not found."));
        if (!rating.getNote().getId().equals(noteId)) {
            throw new ResourceNotFoundException("Rating not found for this note.");
        }

        boolean isOwner = rating.getUser().getId().equals(principal.getId());
        boolean isAdmin = principal.getRole() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("You can only delete your own review.");
        }

        Note note = rating.getNote();
        ratingRepository.delete(rating);
        ratingRepository.flush();
        recalculateNoteStats(note);
    }

    private void recalculateNoteStats(Note note) {
        int count = ratingRepository.countByNoteId(note.getId());
        double avg = count == 0 ? 0.0 : ratingRepository.calculateAverageStarsByNoteId(note.getId());
        note.setRatingCount(count);
        note.setAverageRating(BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP));
        noteRepository.save(note);
    }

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
}
