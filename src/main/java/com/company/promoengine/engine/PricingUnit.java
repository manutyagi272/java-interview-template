
package com.company.promoengine.engine;

import java.math.BigDecimal;

final class PricingUnit {

    private final int lineIndex;
    private final int unitIndex;
    private final String sku;
    private final String category;
    private final BigDecimal originalUnitPrice;

    private BigDecimal currentPrice;
    private boolean bundled;
    private boolean itemDiscounted;

    PricingUnit(
            int lineIndex,
            int unitIndex,
            String sku,
            String category,
            BigDecimal originalUnitPrice
    ) {
        this.lineIndex = lineIndex;
        this.unitIndex = unitIndex;
        this.sku = sku;
        this.category = category;
        this.originalUnitPrice = originalUnitPrice;
        this.currentPrice = originalUnitPrice;
        this.bundled = false;
        this.itemDiscounted = false;
    }


    int lineIndex() {
        return lineIndex;
    }

    int unitIndex() {
        return unitIndex;
    }

    String sku() {
        return sku;
    }

    String category() {
        return category;
    }

    BigDecimal originalUnitPrice() {
        return originalUnitPrice;
    }

    BigDecimal currentPrice() {
        return currentPrice;
    }

    void currentPrice(BigDecimal currentPrice) {
        this.currentPrice = currentPrice;
    }

    boolean bundled() {
        return bundled;
    }

    void bundled(boolean bundled) {
        this.bundled = bundled;
    }

    boolean itemDiscounted() {
        return itemDiscounted;
    }

    void itemDiscounted(boolean itemDiscounted) {
        this.itemDiscounted = itemDiscounted;
    }

}
