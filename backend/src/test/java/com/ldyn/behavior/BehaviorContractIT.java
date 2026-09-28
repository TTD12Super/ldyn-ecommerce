package com.ldyn.behavior;

import static org.assertj.core.api.Assertions.assertThat;
import com.ldyn.catalog.support.CatalogPostgresSupport;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BehaviorContractIT extends CatalogPostgresSupport {
    @Test void acceptsBoundedEventsAndRejectsClientRecommendationScores() throws Exception {
        var guest = browser();
        var accepted = guest.postJson("/api/v1/behavior/events", Map.of("events", List.of(Map.of("type", "PRODUCT_VIEW", "metadata", Map.of("slug", "jade-ring")))), Map.of("X-Behavior-Session", "anonymous-session-001"));
        assertThat(accepted.getStatus()).isEqualTo(200);
        assertThat(guest.json(accepted).get("accepted").asInt()).isEqualTo(1);
        var rejected = guest.postJson("/api/v1/behavior/events", Map.of("events", List.of(Map.of("type", "PRODUCT_VIEW", "metadata", Map.of("recommendationScore", 99)))), Map.of("X-Behavior-Session", "anonymous-session-001"));
        assertThat(rejected.getStatus()).isEqualTo(400);
    }
}
