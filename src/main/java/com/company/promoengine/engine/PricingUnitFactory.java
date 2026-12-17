
package com.company.promoengine.engine;

import com.company.promoengine.domain.Cart;
import com.company.promoengine.domain.CartItem;

import java.util.ArrayList;
import java.util.List;

final class PricingUnitFactory {

    private PricingUnitFactory() {
    }

    static List<PricingUnit> create(Cart cart) {
        List<PricingUnit> units = new ArrayList<>();

        for (int lineIndex = 0; lineIndex < cart.items().size(); lineIndex++) {
            CartItem item = cart.items().get(lineIndex);

            for (int unitIndex = 0; unitIndex < item.quantity(); unitIndex++) {
                units.add(new PricingUnit(
                        lineIndex,
                        unitIndex,
                        item.sku(),
                        item.category(),
                        item.unitPrice()
                ));
            }
        }

        return units;
    }
}
