package com.ldyn.finance.infrastructure;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class FinanceRepository {
    public record Costs(UUID orderId, BigDecimal productCost, BigDecimal shippingCost, BigDecimal paymentFee,
            BigDecimal packagingCost, BigDecimal discountAllocation, BigDecimal refundCost, BigDecimal otherCost) {
        public BigDecimal total() { return productCost.add(shippingCost).add(paymentFee).add(packagingCost).add(refundCost).add(otherCost); }
    }
    public record Summary(BigDecimal revenue, BigDecimal costs, BigDecimal grossProfit, BigDecimal netProfit,
            BigDecimal margin, long paidOrders, BigDecimal averageOrderValue) { }
    private final JdbcTemplate jdbc;
    public FinanceRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public void ensureRole() { jdbc.update("INSERT INTO roles(code) VALUES ('FINANCE') ON CONFLICT DO NOTHING"); }
    public void upsert(Costs c, UUID actor, Instant now) {
        jdbc.update("INSERT INTO order_costs(order_id,product_cost,shipping_cost,payment_fee,packaging_cost,discount_allocation,refund_cost,other_cost,updated_by,created_at,updated_at) VALUES(?,?,?,?,?,?,?,?,?,?,?) ON CONFLICT(order_id) DO UPDATE SET product_cost=EXCLUDED.product_cost,shipping_cost=EXCLUDED.shipping_cost,payment_fee=EXCLUDED.payment_fee,packaging_cost=EXCLUDED.packaging_cost,discount_allocation=EXCLUDED.discount_allocation,refund_cost=EXCLUDED.refund_cost,other_cost=EXCLUDED.other_cost,updated_by=EXCLUDED.updated_by,updated_at=EXCLUDED.updated_at",
                c.orderId(), c.productCost(), c.shippingCost(), c.paymentFee(), c.packagingCost(), c.discountAllocation(), c.refundCost(), c.otherCost(), actor, Timestamp.from(now), Timestamp.from(now));
    }
    public Summary summary(LocalDate from, LocalDate to) {
        var row = jdbc.queryForMap("SELECT COALESCE(SUM(o.total),0) revenue, COUNT(*) paid_orders, COALESCE(AVG(o.total),0) average_order_value, COALESCE(SUM(COALESCE(c.product_cost,0)),0) product_cost, COALESCE(SUM(COALESCE(c.discount_allocation,0)),0) discount_allocation, COALESCE(SUM(COALESCE(c.product_cost,0)+COALESCE(c.shipping_cost,0)+COALESCE(c.payment_fee,0)+COALESCE(c.packaging_cost,0)+COALESCE(c.discount_allocation,0)+COALESCE(c.refund_cost,0)+COALESCE(c.other_cost,0)),0) costs FROM orders o LEFT JOIN order_costs c ON c.order_id=o.id WHERE o.status <> 'CANCELLED' AND o.status <> 'PENDING_PAYMENT' AND o.created_at >= ? AND o.created_at < ?",
                Timestamp.valueOf(from.atStartOfDay()), Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
        var revenue = decimal(row.get("revenue")); var costs = decimal(row.get("costs")); var gross = revenue.subtract(decimal(row.get("product_cost"))).subtract(decimal(row.get("discount_allocation"))); var net = revenue.subtract(costs);
        var margin = revenue.signum() == 0 ? BigDecimal.ZERO : net.multiply(BigDecimal.valueOf(100)).divide(revenue, 2, java.math.RoundingMode.HALF_UP);
        return new Summary(revenue, costs, gross, net, margin, ((Number) row.get("paid_orders")).longValue(), decimal(row.get("average_order_value")));
    }
    private static BigDecimal decimal(Object value) { return value instanceof BigDecimal b ? b : new BigDecimal(String.valueOf(value)); }
}
