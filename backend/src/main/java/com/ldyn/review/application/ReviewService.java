package com.ldyn.review.application;

import com.ldyn.review.infrastructure.ReviewRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewService {
    private final ReviewRepository repository;
    public ReviewService(ReviewRepository repository) { this.repository = repository; }

    @Transactional
    public ReviewRepository.Review createReview(UUID customer, String slug, UUID orderId, int rating, String title, String body, UUID mediaObject) {
        var product = repository.product(slug).orElseThrow(() -> new ReviewFailure(404, "PRODUCT_NOT_FOUND"));
        if (!repository.eligible(customer, product, orderId)) throw new ReviewFailure(403, "PURCHASE_REQUIRED");
        if (mediaObject != null && !repository.validMedia(mediaObject, product)) throw new ReviewFailure(400, "INVALID_MEDIA");
        try { return repository.insertReview(UUID.randomUUID(), product, customer, orderId, rating, title, body, mediaObject, Instant.now()); }
        catch (DuplicateKeyException error) { throw new ReviewFailure(409, "REVIEW_ALREADY_EXISTS"); }
    }
    @Transactional public ReviewRepository.Question ask(UUID customer, String slug, String body) { return repository.insertQuestion(UUID.randomUUID(), repository.product(slug).orElseThrow(() -> new ReviewFailure(404, "PRODUCT_NOT_FOUND")), customer, body, Instant.now()); }
    @Transactional public void moderateReview(UUID id, String status) { repository.moderateReview(id, status); }
    @Transactional public void answer(UUID staff, UUID question, String body) { repository.answer(UUID.randomUUID(), question, staff, body, Instant.now()); }
    @Transactional public void moderateQuestion(UUID id, String status) { repository.moderateQuestion(id, status); }
    @Transactional(readOnly = true) public java.util.List<ReviewRepository.Review> reviews(String slug) { return repository.reviews(slug); }
    @Transactional(readOnly = true) public java.util.List<ReviewRepository.Question> questions(String slug) { return repository.questions(slug); }
    @Transactional(readOnly = true) public java.util.List<ReviewRepository.Review> adminReviews() { return repository.adminReviews(); }
    @Transactional(readOnly = true) public java.util.List<ReviewRepository.Question> adminQuestions() { return repository.adminQuestions(); }
    public static class ReviewFailure extends RuntimeException { public final int status; public ReviewFailure(int status, String message) { super(message); this.status = status; } }
}
