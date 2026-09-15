package com.ldyn.identity.application;

import com.ldyn.identity.domain.ExternalIdentityKey;
import com.ldyn.identity.domain.ExternalProvider;

/** Configuration boundary only: no provider is enabled without a real OIDC adapter.
 * The adapter must use Spring Security Authorization Code/OIDC, validate state, nonce,
 * issuer, audience, expiry and sub, and use a fixed redirect URI and PKCE.
 * Frontend profile JSON must never enter this boundary as proof of identity.
 */
public interface ExternalIdentityProvider {
    ExternalProvider provider();
    ExternalIdentityKey resolveVerifiedIdentity();
}
