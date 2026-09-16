package com.ldyn.identity.web.dto;

import com.ldyn.identity.domain.Role;
import java.util.List;
import java.util.UUID;

public record UserRolesResponse(UUID userId, List<Role> roles) { }
