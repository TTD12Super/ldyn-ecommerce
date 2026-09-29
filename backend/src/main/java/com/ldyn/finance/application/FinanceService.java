package com.ldyn.finance.application;

import com.ldyn.finance.infrastructure.FinanceRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FinanceService {
    private final FinanceRepository repository; private final Clock clock;
    public FinanceService(FinanceRepository repository, Clock clock) { this.repository = repository; this.clock = clock; }
    @Transactional public void record(FinanceRepository.Costs costs, UUID actor) { validate(costs); repository.ensureRole(); repository.upsert(costs, actor, clock.instant()); }
    @Transactional(readOnly = true) public FinanceRepository.Summary summary(LocalDate from, LocalDate to) {
        var end = to == null ? LocalDate.now(clock) : to; var start = from == null ? end.minusDays(30) : from;
        if (start.isAfter(end)) throw new IllegalArgumentException("Invalid date range"); return repository.summary(start, end);
    }
    private static void validate(FinanceRepository.Costs c) { if (c == null || c.orderId() == null || c.productCost().signum() < 0 || c.shippingCost().signum() < 0 || c.paymentFee().signum() < 0 || c.packagingCost().signum() < 0 || c.discountAllocation().signum() < 0 || c.refundCost().signum() < 0 || c.otherCost().signum() < 0) throw new IllegalArgumentException("Invalid costs"); }
}
