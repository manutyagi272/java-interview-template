
package com.company.promoengine.engine;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class DiscountAllocator {

    private DiscountAllocator() {
    }

    static List<BigDecimal> allocate(
            List<BigDecimal> lineValues,
            BigDecimal totalDiscount
    ) {
        if (lineValues == null || totalDiscount == null) {
            throw new IllegalArgumentException("Inputs must not be null");
        }

        if (lineValues.isEmpty()) {
            if (totalDiscount.signum() != 0) {
                throw new IllegalArgumentException(
                        "Cannot allocate a discount across no lines"
                );
            }
            return List.of();
        }

        long discountCents = toMinorUnits(totalDiscount);

        if (discountCents < 0) {
            throw new IllegalArgumentException("Discount must not be negative");
        }

        List<Long> values = lineValues.stream()
                .map(DiscountAllocator::toMinorUnits)
                .toList();

        if (values.stream().anyMatch(value -> value < 0)) {
            throw new IllegalArgumentException("Line values must not be negative");
        }

        long totalValue = values.stream()
                .mapToLong(Long::longValue)
                .sum();

        if (discountCents > totalValue) {
            throw new IllegalArgumentException(
                    "Discount cannot exceed the total line value"
            );
        }

        if (totalValue == 0) {
            if (discountCents == 0) {
                return values.stream()
                        .map(value -> BigDecimal.ZERO.setScale(2))
                        .toList();
            }
            throw new IllegalArgumentException(
                    "Cannot allocate a discount when all line values are zero"
            );
        }

        List<Long> allocations = new ArrayList<>();
        List<Remainder> remainders = new ArrayList<>();

        long allocated = 0;

        for (int i = 0; i < values.size(); i++) {
            BigInteger numerator = BigInteger.valueOf(discountCents)
                    .multiply(BigInteger.valueOf(values.get(i)));

            BigInteger denominator = BigInteger.valueOf(totalValue);

            BigInteger[] division = numerator.divideAndRemainder(denominator);

            long baseShare = division[0].longValueExact();

            allocations.add(baseShare);
            allocated += baseShare;

            remainders.add(new Remainder(i, division[1]));
        }

        long remaining = discountCents - allocated;

        remainders.sort(
                Comparator.comparing(Remainder::remainder).reversed()
                        .thenComparingInt(Remainder::index)
        );

        for (int i = 0; i < remaining; i++) {
            int lineIndex = remainders.get(i).index();
            allocations.set(lineIndex, allocations.get(lineIndex) + 1);
        }

        return allocations.stream()
                .map(cents -> BigDecimal.valueOf(cents, 2))
                .toList();
    }

    private static long toMinorUnits(BigDecimal amount) {
        return amount
                .movePointRight(2)
                .longValueExact();
    }

    private record Remainder(int index, BigInteger remainder) {
    }
}
