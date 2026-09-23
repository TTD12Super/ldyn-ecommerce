package com.ldyn.payment.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import com.ldyn.payment.domain.PaymentFailure;
import com.ldyn.payment.domain.PaymentStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SimulatedPaymentProviderTest {
    private final PaymentProperties properties = new PaymentProperties("simulated", "http://localhost:5173", "secret", Duration.ofMinutes(15));
    private final SimulatedPaymentProvider provider = new SimulatedPaymentProvider(properties);
    @Test void parsesAndVerifiesSignedPaidPayload() {
        String raw = "{\"eventId\":\"evt-1\",\"merchantReference\":\"LDYN-1\",\"providerReference\":\"SIM-1\",\"amount\":1000000,\"currency\":\"VND\",\"status\":\"PAID\"}";
        var event = provider.parse(raw); provider.verify(event, raw, SimulatedPaymentProvider.signatureFor("secret", raw));
        assertThat(event.status()).isEqualTo(PaymentStatus.PAID); assertThat(event.amount()).isEqualByComparingTo("1000000");
    }
    @Test void rejectsWrongSignatureAndMalformedPayload() {
        String raw = "{\"eventId\":\"evt-1\",\"merchantReference\":\"LDYN-1\",\"providerReference\":\"SIM-1\",\"amount\":1,\"currency\":\"VND\",\"status\":\"PAID\"}";
        var event = provider.parse(raw);
        assertThatThrownBy(() -> provider.verify(event, raw, "bad")).isInstanceOf(PaymentFailure.class).hasMessage("PAYMENT_WEBHOOK_SIGNATURE_INVALID");
        assertThatThrownBy(() -> provider.parse("<html>bad</html>")).isInstanceOf(PaymentFailure.class).hasMessage("PAYMENT_WEBHOOK_INVALID");
    }
    @Test void createsRedirectWithoutSettlingPayment() {
        var payment = provider.create(UUID.randomUUID(), "LDYN-1", java.math.BigDecimal.ONE, "VND", Instant.now().plusSeconds(60));
        assertThat(payment.redirectUrl()).contains("/payment-return?paymentId="); assertThat(payment.providerReference()).startsWith("SIM-");
    }
}
