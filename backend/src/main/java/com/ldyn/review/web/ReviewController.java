package com.ldyn.review.web;

import com.ldyn.identity.domain.CustomerPrincipal;
import com.ldyn.review.application.ReviewService;
import com.ldyn.review.infrastructure.ReviewRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController
@RequestMapping("/api/v1")
public class ReviewController {
    private final ReviewService service;
    public ReviewController(ReviewService service){this.service=service;}
    @GetMapping("/products/{slug}/reviews") public List<ReviewRepository.Review> reviews(@PathVariable String slug){return service.reviews(slug);}
    @GetMapping("/products/{slug}/questions") public List<ReviewRepository.Question> questions(@PathVariable String slug){return service.questions(slug);}
    @PostMapping("/products/{slug}/reviews") public ReviewRepository.Review review(@AuthenticationPrincipal CustomerPrincipal p,@PathVariable String slug,@Valid @RequestBody ReviewRequest body){return service.createReview(p.userId(),slug,body.orderId(),body.rating(),body.title(),body.body(),body.mediaObjectId());}
    @PostMapping("/products/{slug}/questions") public ReviewRepository.Question question(@AuthenticationPrincipal CustomerPrincipal p,@PathVariable String slug,@Valid @RequestBody QuestionRequest body){return service.ask(p.userId(),slug,body.body());}
    @GetMapping("/admin/reviews") public List<ReviewRepository.Review> adminReviews(){return service.adminReviews();}
    @PostMapping("/admin/reviews/{id}/moderate") public void moderateReview(@PathVariable UUID id,@Valid @RequestBody ModerationRequest body){service.moderateReview(id,body.status());}
    @GetMapping("/admin/questions") public List<ReviewRepository.Question> adminQuestions(){return service.adminQuestions();}
    @PostMapping("/admin/questions/{id}/answer") public void answer(@AuthenticationPrincipal CustomerPrincipal p,@PathVariable UUID id,@Valid @RequestBody QuestionRequest body){service.answer(p.userId(),id,body.body());}
    @PostMapping("/admin/questions/{id}/moderate") public void moderateQuestion(@PathVariable UUID id,@Valid @RequestBody ModerationRequest body){service.moderateQuestion(id,body.status());}
    public record ReviewRequest(@NotNull UUID orderId,@Min(1) @Max(5) int rating,@Size(max=160) String title,@NotBlank @Size(max=4000) String body,UUID mediaObjectId){}
    public record QuestionRequest(@NotBlank @Size(max=2000) String body){}
    public record ModerationRequest(@Pattern(regexp="PUBLISHED|HIDDEN") String status){}
}
