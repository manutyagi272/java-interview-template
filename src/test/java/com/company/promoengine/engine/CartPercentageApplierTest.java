
package com.company.promoengine.engine;

import com.company.promoengine.domain.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CartPercentageApplierTest {

    @Test
    void shouldCalculateCartPercentageDiscount() {
        DiscountConfig config = new DiscountConfig(
                new BigDecimal("10"),
                null,
                null,
                null,
                null,
                null,
                null
        );

        PromotionRule rule = new PromotionRule(
                "PROMO10",
                "10 percent off",
                RuleType.CART_PERCENTAGE_OFF,
                1,
                null,
                true,
                null,
                null,
                null,
                config
        );

        BigDecimal result = CartPercentageApplier.calculateDiscount(
                new BigDecimal("2000.00"),
                rule
        );

        assertEquals(new BigDecimal("200.00"), result);
    }

    @Test
    void shouldAllowDiscountOfOneHundredPercent() {
        DiscountConfig config = new DiscountConfig(
                new BigDecimal("100"),
                null,
                null,
                null,
                null,
                null,
                null
        );

        PromotionRule rule = new PromotionRule(
                "PROMO100",
                "100 percent off",
                RuleType.CART_PERCENTAGE_OFF,
                1,
                null,
                true,
                null,
                null,
                null,
                config
        );

        BigDecimal result = CartPercentageApplier.calculateDiscount(
                new BigDecimal("500.00"),
                rule
        );

        assertEquals(new BigDecimal("500.00"), result);
    }
}
