package com.datarize.service.price;

import org.springframework.stereotype.Component;

@Component
public class DefaultPriceCalculator implements PriceCalculator {

    @Override
    public PriceResult calculate(int originalPrice, boolean earlyBird, boolean youth, boolean cardDiscount) {
        int price = originalPrice;

        if (earlyBird) {
            price -= (int) (originalPrice * 0.10);
        }
        if (youth) {
            price -= (int) (originalPrice * 0.20);
        }
        if (cardDiscount) {
            price -= (int) (price * 0.05);
        }
        return new PriceResult(originalPrice, price);
    }
}
