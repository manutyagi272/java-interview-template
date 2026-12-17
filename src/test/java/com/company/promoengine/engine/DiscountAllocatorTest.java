
package com.company.promoengine.engine;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DiscountAllocatorTest {

    @Test
    void shouldAllocateDiscountProportionally() {
        List<BigDecimal> lineValues = List.of(
                new BigDecimal("1000.00"),
                new BigDecimal("500.00"),
                new BigDecimal("500.00")
        );

        BigDecimal totalDiscount = new BigDecimal("200.00");

        List<BigDecimal> result =
                DiscountAllocator.allocate(lineValues, totalDiscount);

        assertEquals(
                List.of(
                        new BigDecimal("100.00"),
                        new BigDecimal("50.00"),
                        new BigDecimal("50.00")
                ),
                result
        );
    }


    @Test
    void shouldDistributeRemainingPaiseUsingOriginalLineOrder() {
        List<BigDecimal> lineValues = List.of(
                new BigDecimal("1.00"),
                new BigDecimal("1.00"),
                new BigDecimal("1.00")
        );

        BigDecimal totalDiscount = new BigDecimal("0.05");

        List<BigDecimal> result =
                DiscountAllocator.allocate(lineValues, totalDiscount);

        assertEquals(
                List.of(
                        new BigDecimal("0.02"),
                        new BigDecimal("0.02"),
                        new BigDecimal("0.01")
                ),
                result
        );
    }


    @Test
    void shouldAllocateZeroDiscountToZeroValueLine() {
        List<BigDecimal> lineValues = List.of(
                new BigDecimal("100.00"),
                new BigDecimal("0.00"),
                new BigDecimal("100.00")
        );

        BigDecimal totalDiscount = new BigDecimal("20.00");

        List<BigDecimal> result =
                DiscountAllocator.allocate(lineValues, totalDiscount);

        assertEquals(
                List.of(
                        new BigDecimal("10.00"),
                        new BigDecimal("0.00"),
                        new BigDecimal("10.00")
                ),
                result
        );
    }


    @Test
    void shouldReturnZeroForEveryLineWhenDiscountIsZero() {
        List<BigDecimal> lineValues = List.of(
                new BigDecimal("100.00"),
                new BigDecimal("200.00")
        );

        BigDecimal totalDiscount = new BigDecimal("0.00");

        List<BigDecimal> result =
                DiscountAllocator.allocate(lineValues, totalDiscount);

        assertEquals(
                List.of(
                        new BigDecimal("0.00"),
                        new BigDecimal("0.00")
                ),
                result
        );
    }

    @Test
    void shouldRejectDiscountGreaterThanTotalLineValue() {
        List<BigDecimal> lineValues = List.of(
                new BigDecimal("100.00"),
                new BigDecimal("50.00")
        );

        BigDecimal totalDiscount = new BigDecimal("200.00");

        assertThrows(
                IllegalArgumentException.class,
                () -> DiscountAllocator.allocate(lineValues, totalDiscount)
        );
    }
}
