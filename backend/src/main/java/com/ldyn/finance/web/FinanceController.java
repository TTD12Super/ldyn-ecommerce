package com.ldyn.finance.web;

import com.ldyn.finance.application.FinanceService;
import com.ldyn.finance.infrastructure.FinanceRepository;
import com.ldyn.identity.domain.CustomerPrincipal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/finance")
public class FinanceController {
    public record CostRequest(BigDecimal productCost, BigDecimal shippingCost, BigDecimal paymentFee, BigDecimal packagingCost, BigDecimal discountAllocation, BigDecimal refundCost, BigDecimal otherCost) {
        FinanceRepository.Costs to(UUID order) { return new FinanceRepository.Costs(order, value(productCost), value(shippingCost), value(paymentFee), value(packagingCost), value(discountAllocation), value(refundCost), value(otherCost)); }
        private static BigDecimal value(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
    }
    public record SummaryResponse(BigDecimal revenue, BigDecimal costs, BigDecimal grossProfit, BigDecimal netProfit, BigDecimal margin, long paidOrders, BigDecimal averageOrderValue) {
        static SummaryResponse from(FinanceRepository.Summary s) { return new SummaryResponse(s.revenue(), s.costs(), s.grossProfit(), s.netProfit(), s.margin(), s.paidOrders(), s.averageOrderValue()); }
    }
    private final FinanceService service;
    public FinanceController(FinanceService service) { this.service = service; }
    @GetMapping("/summary") public SummaryResponse summary(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from, @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to) { return SummaryResponse.from(service.summary(from, to)); }
    @PutMapping("/orders/{orderId}/costs") public void costs(@AuthenticationPrincipal CustomerPrincipal principal, @PathVariable UUID orderId, @RequestBody CostRequest body) { service.record(body == null ? null : body.to(orderId), principal.userId()); }
}
