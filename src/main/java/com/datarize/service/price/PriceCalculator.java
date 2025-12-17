package com.datarize.service.price;

public interface PriceCalculator {

    PriceResult calculate(
            int originalPrice,
            boolean earlyBird,
            boolean youth,
            boolean cardDiscount
    );
}
