package com.ldyn.identity.application;

import com.ldyn.identity.domain.ChallengePurpose;
import com.ldyn.identity.domain.CustomerPrincipal;
import com.ldyn.identity.domain.PasswordPolicy;
import com.ldyn.identity.domain.UserEmail;
import com.ldyn.identity.domain.UserStatus;
import com.ldyn.identity.infrastructure.AuthProperties;
import com.ldyn.identity.infrastructure.ChallengeRepository;
import com.ldyn.identity.infrastructure.CredentialRepository;
import com.ldyn.identity.infrastructure.CustomerRepository;
import com.ldyn.identity.infrastructure.CustomerRepository.Customer;
import com.ldyn.identity.infrastructure.SessionRepository;
import com.ldyn.identity.infrastructure.TokenSecrets;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthenticationService {
    /** Deliberately not a record: accidental toString() must not reveal the session secret. */
    public static final class SessionGrant {
        private final String secret;
        private final Customer customer;
        SessionGrant(String secret, Customer customer) { this.secret = secret; this.customer = customer; }
        public String secret() { return secret; }
        public Customer customer() { return customer; }
    }
    private final CustomerRepository customers;
    private final CredentialRepository credentials;
    private final ChallengeRepository challenges;
    private final SessionRepository sessions;
    private final TokenSecrets secrets;
    private final PasswordEncoder passwords;
    private final AuthEmailDelivery delivery;
    private final AuthProperties properties;
    private final Clock clock;
    private final String dummyHash;

    public AuthenticationService(CustomerRepository customers, CredentialRepository credentials,
            ChallengeRepository challenges, SessionRepository sessions, TokenSecrets secrets,
            PasswordEncoder passwords, AuthEmailDelivery delivery, AuthProperties properties, Clock clock) {
        this.customers = customers; this.credentials = credentials; this.challenges = challenges;
        this.sessions = sessions; this.secrets = secrets; this.passwords = passwords;
        this.delivery = delivery; this.properties = properties; this.clock = clock;
        this.dummyHash = passwords.encode(secrets.generate());
    }
    @Transactional
    public Customer register(String email, String password) {
        requirePassword(password);
        delivery.requireAvailable();
        String hash = passwords.encode(password);
        Customer customer = customers.create(UserEmail.normalize(email), clock.instant());
        credentials.create(customer.id(), hash, clock.instant());
        sendChallenge(customer, ChallengePurpose.VERIFY_EMAIL);
        return customer;
    }
    @Transactional
    public void requestChallenge(String email, ChallengePurpose purpose) {
        // Check before account lookup so missing configuration cannot enumerate accounts.
        delivery.requireAvailable();
        customers.findByEmail(UserEmail.normalize(email)).ifPresent(found -> {
            Customer customer = customers.lock(found.id());
            if (customer.status() != UserStatus.ACTIVE) return;
            if (purpose == ChallengePurpose.VERIFY_EMAIL && customer.emailVerified()) return;
            if (purpose == ChallengePurpose.RESET_PASSWORD && credentials.passwordHash(customer.id()).isEmpty()) return;
            sendChallenge(customer, purpose);
        });
    }
    private void sendChallenge(Customer customer, ChallengePurpose purpose) {
        Instant now = clock.instant();
        Instant expires = now.plus(purpose == ChallengePurpose.VERIFY_EMAIL
                ? properties.verificationTtl() : properties.resetTtl());
        String raw = secrets.generate();
        // Serialized by the customer row lock for resends; only the newest challenge survives.
        challenges.consumeAll(customer.id(), purpose, now);
        challenges.create(secrets.hash(raw), customer.id(), purpose, now, expires);
        delivery.send(customer.email(), purpose, raw, expires);
    }
    @Transactional
    public void verifyEmail(String raw) {
        Customer customer = challengeOwner(raw, ChallengePurpose.VERIFY_EMAIL);
        customers.verify(customer.id(), clock.instant());
        challenges.consumeAll(customer.id(), ChallengePurpose.VERIFY_EMAIL, clock.instant());
    }
    @Transactional
    public void resetPassword(String raw, String newPassword) {
        requirePassword(newPassword);
        Customer customer = challengeOwner(raw, ChallengePurpose.RESET_PASSWORD);
        credentials.changePassword(customer.id(), passwords.encode(newPassword), clock.instant());
        challenges.consumeAll(customer.id(), ChallengePurpose.RESET_PASSWORD, clock.instant());
        sessions.revokeAll(customer.id(), clock.instant());
    }
    private Customer challengeOwner(String raw, ChallengePurpose purpose) {
        if (!secrets.wellFormed(raw)) throw AuthFailure.challenge();
        String hash = secrets.hash(raw);
        UUID id = challenges.activeUser(hash, purpose, clock.instant()).orElseThrow(AuthFailure::challenge);
        Customer customer = customers.lock(id);
        // Recheck after acquiring the lock: concurrent confirmations may already have consumed it.
        if (customer.status() != UserStatus.ACTIVE
                || challenges.activeUser(hash, purpose, clock.instant()).isEmpty()) throw AuthFailure.challenge();
        return customer;
    }
    @Transactional
    public SessionGrant login(String email, String password, String previousSession) {
        Optional<Customer> found = customers.findByEmail(UserEmail.normalize(email));
        Customer customer = found.map(value -> customers.lock(value.id())).orElse(null);
        String hash = customer == null ? dummyHash : credentials.passwordHash(customer.id()).orElse(dummyHash);
        boolean matches = passwords.matches(password, hash);
        if (!matches || customer == null || !customer.emailVerified() || customer.status() != UserStatus.ACTIVE) {
            throw AuthFailure.credentials();
        }
        revokeSession(previousSession);
        String raw = secrets.generate();
        sessions.create(secrets.hash(raw), customer.id(), clock.instant(), clock.instant().plus(properties.sessionTtl()));
        return new SessionGrant(raw, customer);
    }
    @Transactional(readOnly = true)
    public Optional<CustomerPrincipal> authenticate(String raw) {
        if (!secrets.wellFormed(raw)) return Optional.empty();
        return sessions.authenticatedUser(secrets.hash(raw), clock.instant()).map(CustomerPrincipal::new);
    }
    @Transactional
    public void revokeSession(String raw) {
        if (secrets.wellFormed(raw)) sessions.revoke(secrets.hash(raw), clock.instant());
    }
    @Transactional(readOnly = true)
    public Customer profile(CustomerPrincipal principal) {
        return customers.findById(principal.userId()).orElseThrow(AuthFailure::credentials);
    }
    private static void requirePassword(String password) {
        if (!PasswordPolicy.accepts(password)) {
            throw new AuthFailure(400, "VALIDATION_FAILED", "Password must contain 15 to 128 characters");
        }
    }
}
