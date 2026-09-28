package com.ldyn.content.application;

import com.ldyn.content.infrastructure.KnowledgeRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class KnowledgeService {
    private final KnowledgeRepository repository;
    public KnowledgeService(KnowledgeRepository repository){this.repository=repository;}
    @Transactional(readOnly=true) public List<KnowledgeRepository.Article> publicArticles(String locale){return repository.publicArticles(locale);}
    @Transactional(readOnly=true) public KnowledgeRepository.Article publicArticle(String slug,String locale){return repository.publicArticle(slug,locale);}
    @Transactional public KnowledgeRepository.Article create(UUID actor, Create request){if(!request.slug().matches("[a-z0-9]+(?:-[a-z0-9]+)*"))throw new IllegalArgumentException("INVALID_SLUG"); return repository.insert(UUID.randomUUID(),request.slug(),actor,request.status(),request.imageUrl(),request.locale(),request.title(),request.excerpt(),request.body(),request.seoTitle(),request.seoDescription(),Instant.now());}
    @Transactional public void publish(UUID id){repository.publish(id);}
    @Transactional(readOnly=true) public List<KnowledgeRepository.Article> adminList(String locale){return repository.adminList(locale);}
    public record Create(String slug,String status,String imageUrl,String locale,String title,String excerpt,String body,String seoTitle,String seoDescription){}
}
