package com.ldyn.finance;

import static org.assertj.core.api.Assertions.assertThat;
import com.ldyn.finance.infrastructure.FinanceRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FinanceMoneyTest {
    @Test
    void costSnapshotTotalsOnlyInternalCosts() {
        var costs = new FinanceRepository.Costs(UUID.randomUUID(), new BigDecimal("100"), new BigDecimal("20"), new BigDecimal("5"), new BigDecimal("3"), BigDecimal.ZERO, new BigDecimal("2"), BigDecimal.ZERO);
        assertThat(costs.total()).isEqualByComparingTo("130");
    }
}
