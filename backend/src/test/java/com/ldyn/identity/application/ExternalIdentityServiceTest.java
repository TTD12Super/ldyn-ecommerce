package com.ldyn.identity.application;

import com.ldyn.identity.domain.ExternalIdentityKey;
import com.ldyn.identity.domain.ExternalProvider;
import com.ldyn.identity.infrastructure.ExternalIdentityRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExternalIdentityServiceTest {
    @Test void identityUsesProviderAndCaseSensitiveSubject() {
        assertThat(new ExternalIdentityKey(ExternalProvider.GOOGLE, "Abc"))
                .isNotEqualTo(new ExternalIdentityKey(ExternalProvider.GOOGLE, "abc"))
                .isNotEqualTo(new ExternalIdentityKey(ExternalProvider.FACEBOOK, "Abc"));
        assertThatThrownBy(() -> new ExternalIdentityKey(ExternalProvider.GOOGLE, " "))
                .isInstanceOf(IllegalArgumentException.class);
    }
    @Test void matchingEmailNeverAuthorizesLinkingAndUnknownSubjectCannotAcquireAnAccount() {
        var repository = mock(ExternalIdentityRepository.class);
        var service = new ExternalIdentityService(repository);
        assertThatThrownBy(() -> service.linkByEmail("owner@gmail.com", UUID.randomUUID()))
                .isInstanceOf(AuthFailure.class).hasMessage("Account ownership confirmation is required");
        verifyNoInteractions(repository);
        var key = new ExternalIdentityKey(ExternalProvider.GOOGLE, "trusted-subject");
        when(repository.owner(key)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.existingOwner(key)).isInstanceOf(AuthFailure.class);
        UUID owner = UUID.randomUUID();
        when(repository.owner(key)).thenReturn(Optional.of(owner));
        assertThat(service.existingOwner(key)).isEqualTo(owner);
    }
}
