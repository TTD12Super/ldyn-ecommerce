package com.ldyn.behavior.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ldyn.behavior.infrastructure.BehaviorRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BehaviorService {
    private final BehaviorRepository repository; private final ObjectMapper mapper;
    public BehaviorService(BehaviorRepository repository,ObjectMapper mapper){this.repository=repository;this.mapper=mapper;}
    @Transactional public int record(String session, UUID user, List<Event> events){if(session==null||!session.matches("[A-Za-z0-9_-]{16,64}")||events==null||events.isEmpty()||events.size()>50)throw new IllegalArgumentException("INVALID_BATCH"); for(Event event:events){if(!BehaviorRepository.TYPES.contains(event.type())||event.metadata()==null||event.metadata().isArray()||event.metadata().size()>32||event.metadata().has("score")||event.metadata().has("recommendationScore"))throw new IllegalArgumentException("INVALID_EVENT"); repository.insert(UUID.randomUUID(),session,user,event.type(),event.metadata(),event.occurredAt()==null?Instant.now():event.occurredAt(),mapper);} return events.size();}
    public record Event(String type, JsonNode metadata, Instant occurredAt){}
}
