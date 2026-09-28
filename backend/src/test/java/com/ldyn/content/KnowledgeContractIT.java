package com.ldyn.content;

import static org.assertj.core.api.Assertions.assertThat;
import com.ldyn.catalog.support.CatalogPostgresSupport;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class KnowledgeContractIT extends CatalogPostgresSupport {
    @Test void draftIsHiddenUntilAdminPublishesAndPublishedArticleIsBilingualReady() throws Exception {
        var admin = admin();
        var draft = admin.postJson("/api/v1/admin/knowledge", Map.of("slug", "jade-care", "status", "DRAFT", "locale", "vi", "title", "Chăm sóc ngọc", "excerpt", "Hướng dẫn ngắn", "body", "Bảo quản nơi khô ráo.", "seoTitle", "Chăm sóc ngọc"));
        assertThat(draft.getStatus()).isEqualTo(200);
        UUID id = UUID.fromString(admin.json(draft).get("id").asText());
        var guest = browser();
        assertThat(guest.getPath("/api/v1/knowledge").getStatus()).isEqualTo(200);
        assertThat(guest.json(guest.getPath("/api/v1/knowledge"))).isEmpty();
        assertThat(admin.postJson("/api/v1/admin/knowledge/" + id + "/publish", Map.of()).getStatus()).isEqualTo(200);
        assertThat(guest.json(guest.getPath("/api/v1/knowledge/jade-care?locale=vi")).get("title").asText()).isEqualTo("Chăm sóc ngọc");
    }
}
