package com.ldyn.content.web;

import com.ldyn.content.application.KnowledgeService;
import com.ldyn.content.application.KnowledgeService.Create;
import com.ldyn.content.infrastructure.KnowledgeRepository.Article;
import com.ldyn.identity.domain.CustomerPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class KnowledgeController {
    private final KnowledgeService service;
    public KnowledgeController(KnowledgeService service){this.service=service;}
    @GetMapping("/knowledge") public List<Article> list(@RequestParam(defaultValue="vi") String locale){return service.publicArticles(locale);}
    @GetMapping("/knowledge/{slug}") public Article article(@PathVariable String slug,@RequestParam(defaultValue="vi") String locale){return service.publicArticle(slug,locale);}
    @GetMapping("/admin/knowledge") public List<Article> admin(@RequestParam(defaultValue="vi") String locale){return service.adminList(locale);}
    @PostMapping("/admin/knowledge") public Article create(@AuthenticationPrincipal CustomerPrincipal p,@Valid @RequestBody CreateRequest request){return service.create(p.userId(),new Create(request.slug(),request.status(),request.imageUrl(),request.locale(),request.title(),request.excerpt(),request.body(),request.seoTitle(),request.seoDescription()));}
    @PostMapping("/admin/knowledge/{id}/publish") public void publish(@PathVariable UUID id){service.publish(id);}
    public record CreateRequest(@Pattern(regexp="[a-z0-9]+(?:-[a-z0-9]+)*") String slug,@Pattern(regexp="DRAFT|PUBLISHED") String status,String imageUrl,@Pattern(regexp="vi|en") String locale,@NotBlank @Size(max=240) String title,@NotBlank @Size(max=600) String excerpt,@NotBlank String body,@Size(max=240) String seoTitle,@Size(max=600) String seoDescription){}
}
