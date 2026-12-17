
package com.company.promoengine.engine;

import com.company.promoengine.domain.DiscountConfig;
import com.company.promoengine.domain.PromotionRule;
import com.company.promoengine.domain.RuleType;
import com.company.promoengine.domain.BundleComponent;
import com.company.promoengine.domain.RuleConditions;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

final class PromotionValidator {

    private PromotionValidator() {
    }

    static String validate(PromotionRule rule) {

        // Check whether the rule itself exists.
        if (rule == null) {
            return "Promotion rule must not be null";
        }

        // Check whether the promotion type exists.
        if (rule.type() == null) {
            return "Promotion type is required";
        }

        DiscountConfig config = rule.discountConfig();

        if (config == null) {
            return "Discount configuration is missing";
        }

        if (rule.type() == RuleType.PERCENTAGE_OFF_CATEGORY
                || rule.type() == RuleType.CART_PERCENTAGE_OFF) {

            BigDecimal percentage = config.percentage();

            if (percentage == null
                    || percentage.compareTo(BigDecimal.ZERO) <= 0
                    || percentage.compareTo(new BigDecimal("100")) > 0) {
                return "Percentage must be greater than 0 and at most 100";
            }
        }

        if (rule.type() == RuleType.PERCENTAGE_OFF_CATEGORY) {
            RuleConditions conditions = rule.conditions();

            if (conditions == null
                    || conditions.category() == null
                    || conditions.category().isBlank()) {
                return "Category is required";
            }
        }

        if (config.maxDiscountAmount() != null
                && config.maxDiscountAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return "Maximum discount amount must be greater than zero";
        }


        if (rule.type() == RuleType.BUY_X_GET_CHEAPEST_FREE) {

            Integer buyQuantity = config.buyQuantity();
            Integer freeQuantity = config.freeQuantity();

            if (buyQuantity == null || buyQuantity < 1
                    || freeQuantity == null || freeQuantity < 1) {
                return "Buy quantity and free quantity must both be at least 1";
            }

            RuleConditions conditions = rule.conditions();

            if (conditions == null
                    || conditions.skus() == null
                    || conditions.skus().isEmpty()) {
                return "At least one SKU is required";
            }

            if (conditions.skus().stream()
                    .anyMatch(sku -> sku == null || sku.isBlank())) {
                return "SKU entries must not be blank";
            }
        }





        if (rule.type() == RuleType.BUNDLE_FIXED_PRICE) {

            if (config.bundlePrice() == null
                    || config.bundlePrice().compareTo(BigDecimal.ZERO) < 0) {
                return "Bundle price must be zero or greater";
            }

            RuleConditions conditions = rule.conditions();

            if (conditions == null
                    || conditions.components() == null
                    || conditions.components().isEmpty()) {
                return "Bundle components must not be empty";
            }

            Set<String> seenSkus = new HashSet<>();

            for (BundleComponent component : conditions.components()) {

                if (component == null
                        || component.sku() == null
                        || component.sku().isBlank()
                        || component.quantity() < 1) {
                    return "Each bundle component must have a valid SKU and quantity of at least 1";
                }

                if (!seenSkus.add(component.sku())) {
                    return "Bundle component SKUs must be unique";
                }
            }
        }


        if (rule.type() == RuleType.TIERED_SPEND) {

            if (config.tiers() == null || config.tiers().isEmpty()) {
                return "At least one spend tier is required";
            }

            for (var tier : config.tiers()) {

                if (tier == null
                        || tier.minSubtotal() == null
                        || tier.minSubtotal().compareTo(BigDecimal.ZERO) < 0) {
                    return "Each tier must have a minimum subtotal of zero or greater";
                }

                boolean hasPercentage = tier.percentage() != null;
                boolean hasAmount = tier.amount() != null;

                if (hasPercentage == hasAmount) {
                    return "Each tier must define exactly one of percentage or amount";
                }

                if (hasPercentage
                        && (tier.percentage().compareTo(BigDecimal.ZERO) <= 0
                        || tier.percentage().compareTo(new BigDecimal("100")) > 0)) {
                    return "Tier percentage must be greater than 0 and at most 100";
                }

                if (hasAmount && tier.amount().compareTo(BigDecimal.ZERO) <= 0) {
                    return "Tier amount must be greater than zero";
                }
            }
        }


        if (rule.type() == RuleType.COUPON_PAYMENT_OFF) {
            RuleConditions conditions = rule.conditions();

            if (conditions == null
                    || conditions.couponCode() == null
                    || conditions.couponCode().isBlank()) {
                return "Coupon code is required";
            }

            if (conditions.paymentMethod() != null
                    && conditions.paymentMethod().isBlank()) {
                return "Payment method must not be blank";
            }

            boolean hasPercentage = config.percentage() != null;
            boolean hasAmount = config.amount() != null;

            if (hasPercentage == hasAmount) {
                return "Exactly one of percentage or amount must be configured";
            }

            if (hasPercentage
                    && (config.percentage().compareTo(BigDecimal.ZERO) <= 0
                    || config.percentage().compareTo(new BigDecimal("100")) > 0)) {
                return "Coupon percentage must be greater than 0 and at most 100";
            }

            if (hasAmount && config.amount().compareTo(BigDecimal.ZERO) <= 0) {
                return "Coupon amount must be greater than zero";
            }
        }


        return null;
    }
}
