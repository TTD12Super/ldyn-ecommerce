package com.ldyn.identity.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {

    @Test
    void registrationCreatesAnActiveUserWithCanonicalIdentityAndTimestamps() {
        User user = User.register(" Customer@Example.COM ");

        assertThat(user.getId()).isNotNull();
        assertThat(user.getEmail()).isEqualTo("customer@example.com");
        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.getCreatedAt()).isNotNull();
        assertThat(user.getUpdatedAt()).isEqualTo(user.getCreatedAt());
    }
}
