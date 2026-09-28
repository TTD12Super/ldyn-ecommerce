package com.ldyn.behavior.infrastructure;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class BehaviorRepository {
    public static final Set<String> TYPES=Set.of("PRODUCT_IMPRESSION","PRODUCT_VIEW","LONG_PRODUCT_VIEW","IMAGE_ZOOM","VIDEO_PLAY","CERTIFICATE_VIEW","SEARCH","FILTER_APPLIED","PRODUCT_COMPARE","ADD_TO_WISHLIST","ADD_TO_CART","CHECKOUT_STARTED","PURCHASED","ARTICLE_VIEW","PAGE_VIEW");
    private final JdbcTemplate jdbc; public BehaviorRepository(JdbcTemplate jdbc){this.jdbc=jdbc;}
    public void insert(UUID id,String session,UUID user,String type,JsonNode metadata,Instant occurred,ObjectMapper mapper){jdbc.update("INSERT INTO behavior_events(id,session_id,user_id,event_type,metadata,occurred_at,created_at) VALUES(?,?,?, ?,?::jsonb,?,?)",id,session,user,type,metadata.toString(),Timestamp.from(occurred),Timestamp.from(Instant.now()));}
}
