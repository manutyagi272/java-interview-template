package com.company.promoengine.engine;

import com.company.promoengine.domain.Cart;
import com.company.promoengine.domain.CartItem;
import com.company.promoengine.domain.ItemizedLine;
import com.company.promoengine.domain.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

final class PricingCalculator {

    private PricingCalculator() {
    }

    static BigDecimal subtotal(List<PricingUnit> units) {
        return units.stream()
                .map(PricingUnit::currentPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }


    static List<ItemizedLine> toItemizedLines(
            Cart cart,
            List<PricingUnit> units
    ) {
        List<ItemizedLine> lines = new ArrayList<>();

        for (int lineIndex = 0; lineIndex < cart.items().size(); lineIndex++) {
            CartItem item = cart.items().get(lineIndex);
            final int currentLineIndex = lineIndex;
            BigDecimal finalExtended = units.stream()
                    .filter(unit -> unit.lineIndex() == currentLineIndex)
                    .map(PricingUnit::currentPrice)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal originalExtended =
                    Money.extended(item.unitPrice(), item.quantity());

            finalExtended = Money.of(finalExtended);

            BigDecimal discount =
                    Money.of(originalExtended.subtract(finalExtended));

            lines.add(new ItemizedLine(
                    item.sku(),
                    item.category(),
                    item.quantity(),
                    Money.of(item.unitPrice()),
                    originalExtended,
                    discount,
                    finalExtended
            ));
        }

        return List.copyOf(lines);
    }
}
