package com.ldyn.identity.application;

import com.ldyn.identity.domain.ExternalIdentityKey;
import com.ldyn.identity.infrastructure.ExternalIdentityRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Safe boundary for configured adapters. Linking stays closed until an ownership flow exists. */
@Service
public class ExternalIdentityService {
    private final ExternalIdentityRepository identities;
    public ExternalIdentityService(ExternalIdentityRepository identities) { this.identities = identities; }
    @Transactional(readOnly = true)
    public UUID existingOwner(ExternalIdentityKey verifiedKey) {
        return identities.owner(verifiedKey).orElseThrow(() ->
                new AuthFailure(409, "OWNERSHIP_CONFIRMATION_REQUIRED", "Account ownership confirmation is required"));
    }
    public void linkByEmail(String providerEmail, UUID proposedUserId) {
        throw new AuthFailure(409, "OWNERSHIP_CONFIRMATION_REQUIRED", "Account ownership confirmation is required");
    }
}
