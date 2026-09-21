package com.ldyn.identity;

import com.ldyn.identity.application.AuthFailure;
import com.ldyn.identity.domain.ChallengePurpose;
import com.ldyn.identity.domain.ExternalIdentityKey;
import com.ldyn.identity.domain.ExternalProvider;
import com.ldyn.identity.domain.User;
import com.ldyn.identity.infrastructure.ExternalIdentityRepository;
import com.ldyn.identity.infrastructure.TokenSecrets;
import com.ldyn.identity.support.AuthPostgresSupport;
import jakarta.persistence.EntityManagerFactory;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import static org.assertj.core.api.Assertions.*;

class AuthenticationPersistenceIT extends AuthPostgresSupport {
    @Autowired private TokenSecrets secrets;
    @Autowired private ExternalIdentityRepository external;
    @Autowired private EntityManagerFactory entityManagers;
    @Autowired private Flyway flyway;
    @Autowired private DataSource dataSource;

    @Test void migrationsAndJpaValidateAgainstPostgresAndStoreOnlyHashedSecrets() {
        String email = "persistence@example.com";
        var customer = service.register(email, PASSWORD);
        String verification = mailbox.token(email, ChallengePurpose.VERIFY_EMAIL);
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("10");
        assertThat(entityManagers.getProperties()).containsEntry("hibernate.hbm2ddl.auto", "validate");
        var em = entityManagers.createEntityManager();
        try { assertThat(em.find(User.class, customer.id()).isEmailVerified()).isFalse(); }
        finally { em.close(); }
        assertThat(jdbc.queryForObject("SELECT password_hash FROM user_credentials WHERE user_id = ?", String.class, customer.id()))
                .startsWith("$argon2id$").doesNotContain(PASSWORD);
        assertThat(jdbc.queryForObject("SELECT token_hash FROM auth_challenges WHERE user_id = ?", String.class, customer.id()))
                .isEqualTo(secrets.hash(verification)).isNotEqualTo(verification);
        service.verifyEmail(verification);
        var grant = service.login(email, PASSWORD, null);
        assertThat(jdbc.queryForObject("SELECT token_hash FROM auth_sessions WHERE user_id = ?", String.class, customer.id()))
                .isEqualTo(secrets.hash(grant.secret())).isNotEqualTo(grant.secret());
        assertThat(service.authenticate(secrets.hash(grant.secret()))).isEmpty();
        service.requestChallenge(email, ChallengePurpose.RESET_PASSWORD);
        String reset = mailbox.token(email, ChallengePurpose.RESET_PASSWORD);
        assertThat(jdbc.queryForObject("SELECT token_hash FROM auth_challenges WHERE purpose = 'RESET_PASSWORD'", String.class))
                .isEqualTo(secrets.hash(reset));
        service.resetPassword(reset, "a replacement passphrase4!");
        assertThat(service.authenticate(grant.secret())).isEmpty();
        assertThat(jdbc.queryForObject("SELECT consumed_at IS NOT NULL FROM auth_challenges WHERE token_hash = ?", Boolean.class, secrets.hash(reset))).isTrue();
        assertThat(jdbc.queryForObject("SELECT revoked_at IS NOT NULL FROM auth_sessions WHERE token_hash = ?", Boolean.class, secrets.hash(grant.secret()))).isTrue();
    }
    @Test void upgradesPopulatedV1WithoutDeletingExistingCustomers() {
        String schema = "upgrade_" + UUID.randomUUID().toString().replace("-", "");
        var initial = Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).target("1").load();
        initial.migrate();
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO " + schema + ".users(id,email) VALUES(?,?)", id, "legacy@example.com");
        var upgrade = Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).load();
        upgrade.migrate();
        assertThat(upgrade.validateWithResult().validationSuccessful).isTrue();
        assertThat(jdbc.queryForObject("SELECT email FROM " + schema + ".users WHERE id = ?", String.class, id)).isEqualTo("legacy@example.com");
        assertThat(jdbc.queryForObject("SELECT email_verified FROM " + schema + ".users WHERE id = ?", Boolean.class, id)).isFalse();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM " + schema + ".user_credentials", Integer.class)).isZero();
    }
    @Test void concurrentRegistrationHasOneWinnerAndNoOrphanCredentials() throws Exception {
        var barrier = new CyclicBarrier(2);
        Callable<Boolean> register = () -> {
            barrier.await();
            try { service.register("race@example.com", PASSWORD); return true; }
            catch (DataIntegrityViolationException expected) { return false; }
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(register); var second = executor.submit(register);
            assertThat(List.of(first.get(), second.get())).containsExactlyInAnyOrder(true, false);
        }
        for (String table : new String[]{"users", "user_credentials", "auth_challenges"}) {
            assertThat(jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class)).isEqualTo(1);
        }
    }
    @Test void concurrentConfirmationsConsumeChallengeExactlyOnce() throws Exception {
        service.register("confirm-race@example.com", PASSWORD);
        String token = mailbox.token("confirm-race@example.com", ChallengePurpose.VERIFY_EMAIL);
        var barrier = new CyclicBarrier(2);
        Callable<Boolean> confirm = () -> {
            barrier.await();
            try { service.verifyEmail(token); return true; } catch (AuthFailure expected) { return false; }
        };
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(confirm); var second = executor.submit(confirm);
            assertThat(List.of(first.get(), second.get())).containsExactlyInAnyOrder(true, false);
        }
    }
    @Test void passwordResetAndLoginSerializeSoOldCredentialsCannotLeaveAnActiveSession() throws Exception {
        String email = "reset-race@example.com"; verifiedCustomer(email);
        service.requestChallenge(email, ChallengePurpose.RESET_PASSWORD);
        String token = mailbox.token(email, ChallengePurpose.RESET_PASSWORD);
        var barrier = new CyclicBarrier(2);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var login = executor.submit(() -> {
                barrier.await();
                try { return service.login(email, PASSWORD, null).secret(); } catch (AuthFailure expected) { return null; }
            });
            var reset = executor.submit(() -> { barrier.await(); service.resetPassword(token, "replacement passphrase5!"); return true; });
            assertThat(reset.get()).isTrue();
            String possibleSession = login.get();
            assertThat(service.authenticate(possibleSession)).isEmpty();
        }
        assertThatThrownBy(() -> service.login(email, PASSWORD, null)).isInstanceOf(AuthFailure.class);
    }
    @Test void providerSubjectUniquenessAndForeignKeysAreDatabaseEnforced() {
        UUID first = service.register("first@example.com", PASSWORD).id();
        UUID second = service.register("second@example.com", PASSWORD).id();
        var key = new ExternalIdentityKey(ExternalProvider.GOOGLE, "provider-subject");
        external.insert(first, key, clock.instant());
        assertThat(external.owner(key)).contains(first);
        assertThatThrownBy(() -> external.insert(second, key, clock.instant())).isInstanceOf(DuplicateKeyException.class);
        external.insert(second, new ExternalIdentityKey(ExternalProvider.FACEBOOK, "provider-subject"), clock.instant());
        assertThatThrownBy(() -> external.insert(UUID.randomUUID(), new ExternalIdentityKey(ExternalProvider.ZALO, "new"), clock.instant()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("UPDATE users SET email = 'FIRST@example.com' WHERE id = ?", first))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
    @Test void persistenceRejectsExpiredSessionsAndPreservesRevocation() {
        String email = "expiry@example.com"; verifiedCustomer(email);
        var first = service.login(email, PASSWORD, null);
        assertThat(service.authenticate(first.secret())).isPresent();
        clock.advance(Duration.ofHours(8));
        assertThat(service.authenticate(first.secret())).isEmpty();
        var second = service.login(email, PASSWORD, null);
        service.revokeSession(second.secret()); service.revokeSession(second.secret());
        assertThat(service.authenticate(second.secret())).isEmpty();
    }
}
