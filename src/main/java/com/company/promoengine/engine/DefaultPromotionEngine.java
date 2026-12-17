package com.company.promoengine.engine;

import com.company.promoengine.domain.*;

import java.math.BigDecimal;
import java.util.*;

import org.springframework.stereotype.Component;

/**
 * Evaluates promotion rules in deterministic order and applies eligible
 * discounts to individual pricing units.
 *
 * <p>Each rule produces an audit entry. Discounts are applied sequentially,
 * so later rules operate on the updated prices.</p>
 */

@Component
public class DefaultPromotionEngine implements PromotionEngine {

    @Override
    public EvaluationResult evaluate(Cart cart, List<PromotionRule> promotions) {
        Objects.requireNonNull(cart, "cart");
        Objects.requireNonNull(promotions, "promotions");

        // 1. Expand cart items into individual pricing units.
        List<PricingUnit> units = PricingUnitFactory.create(cart);

        // 2. Calculate the original cart subtotal.
        BigDecimal originalSubtotal = Money.of(PricingCalculator.subtotal(units));

        // 4. Sort promotions in deterministic order.
        List<PromotionRule> sortedPromotions =
                PromotionSorter.sort(promotions);


        Set<String> claimedGroups = new HashSet<>();
        List<AuditEntry> audit = new ArrayList<>();

        for (PromotionRule rule : sortedPromotions) {

            String reason = PromotionEligibility.checkPreconditions(
                    rule,
                    cart.evaluationTimestamp(),
                    claimedGroups
            );



            if (reason != null) {
                audit.add(new AuditEntry(
                        rule.id(),
                        rule.name(),
                        rule.type(),
                        RuleStatus.SKIPPED,
                        Money.ZERO,
                        reason
                ));
                continue;
            }

            if (rule.type() == RuleType.PERCENTAGE_OFF_CATEGORY) {

                List<PricingUnit> eligibleUnits =
                        CategoryPercentageApplier.eligibleUnits(units, rule);

                Map<Integer, BigDecimal> discountsByLine =
                        CategoryPercentageApplier.calculateLineDiscounts(
                                eligibleUnits,
                                rule
                        );

                BigDecimal discount = discountsByLine.values().stream()
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                if (discount.signum() <= 0) {
                    audit.add(new AuditEntry(
                            rule.id(),
                            rule.name(),
                            rule.type(),
                            RuleStatus.SKIPPED,
                            Money.ZERO,
                            "No eligible units or no discount available"
                    ));
                    continue;
                }

                CategoryPercentageApplier.applyDiscount(
                        eligibleUnits,
                        discountsByLine
                );

                audit.add(new AuditEntry(
                        rule.id(),
                        rule.name(),
                        rule.type(),
                        RuleStatus.APPLIED,
                        Money.of(discount),
                        "Category percentage discount applied"
                ));

                if (rule.exclusiveGroup() != null
                        && !rule.exclusiveGroup().isBlank()) {
                    claimedGroups.add(rule.exclusiveGroup());
                }

                continue;
            }

            if (rule.type() == RuleType.CART_PERCENTAGE_OFF) {
                List<PricingUnit> eligibleUnits =
                        CartPercentageApplier.eligibleUnits(units, rule);

                BigDecimal eligibleSubtotal =
                        CartPercentageApplier.eligibleSubtotal(eligibleUnits);

                BigDecimal discount =
                        CartPercentageApplier.calculateDiscount(eligibleSubtotal, rule);

                if (discount.signum() <= 0) {
                    audit.add(new AuditEntry(
                            rule.id(),
                            rule.name(),
                            rule.type(),
                            RuleStatus.SKIPPED,
                            Money.ZERO,
                            "Eligible subtotal is zero; no discount to apply"
                    ));
                    continue;
                }

                Map<Integer, BigDecimal> discountsByLine =
                        CartPercentageApplier.allocateDiscount(eligibleUnits, discount);

                CartPercentageApplier.applyDiscounts(eligibleUnits, discountsByLine);

                audit.add(new AuditEntry(
                        rule.id(),
                        rule.name(),
                        rule.type(),
                        RuleStatus.APPLIED,
                        Money.of(discount),
                        "Cart percentage discount applied"
                ));

                if (rule.exclusiveGroup() != null && !rule.exclusiveGroup().isBlank()) {
                    claimedGroups.add(rule.exclusiveGroup());
                }

                continue;
            }

            if (rule.type() == RuleType.BUY_X_GET_CHEAPEST_FREE) {

                List<PricingUnit> eligibleUnits =
                        BuyXGetCheapestFreeApplier.eligibleUnits(units, rule);

                BigDecimal discount =
                        BuyXGetCheapestFreeApplier.apply(eligibleUnits, rule);

                if (discount.signum() <= 0) {
                    audit.add(new AuditEntry(
                            rule.id(),
                            rule.name(),
                            rule.type(),
                            RuleStatus.SKIPPED,
                            Money.ZERO,
                            "No complete Buy X Get Y group available"
                    ));
                    continue;
                }

                audit.add(new AuditEntry(
                        rule.id(),
                        rule.name(),
                        rule.type(),
                        RuleStatus.APPLIED,
                        Money.of(discount),
                        "Buy X Get Cheapest Y Free promotion applied"
                ));

                if (rule.exclusiveGroup() != null
                        && !rule.exclusiveGroup().isBlank()) {
                    claimedGroups.add(rule.exclusiveGroup());
                }

                continue;
            }


            if (rule.type() == RuleType.BUNDLE_FIXED_PRICE) {

                BigDecimal discount =
                        BundleFixedPriceApplier.apply(units, rule);

                if (discount.signum() <= 0) {
                    audit.add(new AuditEntry(
                            rule.id(),
                            rule.name(),
                            rule.type(),
                            RuleStatus.SKIPPED,
                            Money.ZERO,
                            "No complete bundle with positive savings available"
                    ));
                    continue;
                }

                audit.add(new AuditEntry(
                        rule.id(),
                        rule.name(),
                        rule.type(),
                        RuleStatus.APPLIED,
                        discount,
                        "Fixed-price bundle applied successfully"
                ));

                if (rule.exclusiveGroup() != null
                        && !rule.exclusiveGroup().isBlank()) {
                    claimedGroups.add(rule.exclusiveGroup());
                }

                continue;
            }


            if (rule.type() == RuleType.TIERED_SPEND) {

                List<PricingUnit> eligibleUnits =
                        CartPercentageApplier.eligibleUnits(units, rule);

                BigDecimal eligibleSubtotal =
                        CartPercentageApplier.eligibleSubtotal(eligibleUnits);

                SpendTier selectedTier =
                        TieredSpendApplier.selectTier(eligibleSubtotal, rule);

                BigDecimal discount =
                        TieredSpendApplier.calculateDiscount(
                                eligibleSubtotal,
                                selectedTier
                        );

                if (discount.signum() <= 0) {
                    audit.add(new AuditEntry(
                            rule.id(),
                            rule.name(),
                            rule.type(),
                            RuleStatus.SKIPPED,
                            Money.ZERO,
                            "No qualifying spend tier or no discount available"
                    ));
                    continue;
                }

                var discountsByLine =
                        CartPercentageApplier.allocateDiscount(
                                eligibleUnits,
                                discount
                        );

                CartPercentageApplier.applyDiscounts(
                        eligibleUnits,
                        discountsByLine
                );

                audit.add(new AuditEntry(
                        rule.id(),
                        rule.name(),
                        rule.type(),
                        RuleStatus.APPLIED,
                        discount,
                        "Qualifying spend tier applied successfully"
                ));

                if (rule.exclusiveGroup() != null
                        && !rule.exclusiveGroup().isBlank()) {
                    claimedGroups.add(rule.exclusiveGroup());
                }

                continue;
            }



            if (rule.type() == RuleType.COUPON_PAYMENT_OFF) {

                if (!CouponPaymentApplier.matches(cart, rule)) {
                    audit.add(new AuditEntry(
                            rule.id(),
                            rule.name(),
                            rule.type(),
                            RuleStatus.SKIPPED,
                            Money.ZERO,
                            "Coupon code or payment method did not match"
                    ));
                    continue;
                }

                List<PricingUnit> eligibleUnits =
                        CartPercentageApplier.eligibleUnits(units, rule);

                BigDecimal eligibleSubtotal =
                        CartPercentageApplier.eligibleSubtotal(eligibleUnits);

                BigDecimal discount =
                        CouponPaymentApplier.calculateDiscount(
                                eligibleSubtotal,
                                rule
                        );

                if (discount.signum() <= 0) {
                    audit.add(new AuditEntry(
                            rule.id(),
                            rule.name(),
                            rule.type(),
                            RuleStatus.SKIPPED,
                            Money.ZERO,
                            "No eligible subtotal available for coupon discount"
                    ));
                    continue;
                }

                var discountsByLine =
                        CartPercentageApplier.allocateDiscount(
                                eligibleUnits,
                                discount
                        );

                CartPercentageApplier.applyDiscounts(
                        eligibleUnits,
                        discountsByLine
                );

                audit.add(new AuditEntry(
                        rule.id(),
                        rule.name(),
                        rule.type(),
                        RuleStatus.APPLIED,
                        discount,
                        "Coupon and payment conditions matched"
                ));

                if (rule.exclusiveGroup() != null
                        && !rule.exclusiveGroup().isBlank()) {
                    claimedGroups.add(rule.exclusiveGroup());
                }

                continue;
            }

        }


        BigDecimal finalTotal = Money.of(PricingCalculator.subtotal(units));
        BigDecimal totalDiscount = Money.of(originalSubtotal.subtract(finalTotal));

        List<ItemizedLine> lines =
                PricingCalculator.toItemizedLines(cart, units);

        return new EvaluationResult(
                cart.cartId(),
                cart.currency(),
                originalSubtotal,
                totalDiscount,
                finalTotal,
                lines,
                audit
        );
    }

}
