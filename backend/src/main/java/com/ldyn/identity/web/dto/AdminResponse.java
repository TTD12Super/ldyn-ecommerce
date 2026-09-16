package com.ldyn.identity.web.dto;

import com.ldyn.identity.domain.Role;
import java.util.List;
import java.util.UUID;

public record AdminResponse(UUID id, String email, List<Role> roles) { }
