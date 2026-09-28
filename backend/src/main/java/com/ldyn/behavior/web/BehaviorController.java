package com.ldyn.behavior.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.ldyn.behavior.application.BehaviorService;
import com.ldyn.identity.domain.CustomerPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/behavior")
public class BehaviorController {
    private final BehaviorService service; public BehaviorController(BehaviorService service){this.service=service;}
    @PostMapping("/events") public BatchResponse events(@RequestHeader("X-Behavior-Session") String session,@AuthenticationPrincipal CustomerPrincipal principal,@Valid @RequestBody BatchRequest request){return new BatchResponse(service.record(session,principal==null?null:principal.userId(),request.events().stream().map(e -> new com.ldyn.behavior.application.BehaviorService.Event(e.type(),e.metadata(),e.occurredAt())).toList()));}
    public record BatchRequest(@NotEmpty @Size(max=50) List<EventRequest> events){}
    public record EventRequest(@NotBlank @Size(max=32) String type, @NotNull JsonNode metadata, Instant occurredAt){}
    public record BatchResponse(int accepted){}
}
