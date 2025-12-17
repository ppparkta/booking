package com.datarize.service.price;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class DefaultPriceCalculatorTest {

    DefaultPriceCalculator calculator = new DefaultPriceCalculator();

    @ParameterizedTest(name = "earlyBird={0}, youth={1}, cardDiscount={2}")
    @MethodSource("discountCases")
    @DisplayName("할인율을 계산한다.")
    void calculate_all_discount_combinations(
            boolean earlyBird,
            boolean youth,
            boolean cardDiscount,
            int expectedFinalPrice
    ) {
        // given
        int originalPrice = 1000;

        // when
        PriceResult result =
                calculator.calculate(originalPrice, earlyBird, youth, cardDiscount);

        // then
        assertThat(result.originalPrice()).isEqualTo(1000);
        assertThat(result.finalPrice()).isEqualTo(expectedFinalPrice);
    }

    static Stream<Arguments> discountCases() {
        return Stream.of(
                // earlyBird, youth, cardDiscount, expectedFinalPrice

                // 할인 없음
                Arguments.of(false, false, false, 1000),

                // 조조 할인 10%
                Arguments.of(true, false, false, 900),

                // 청소년 할인 20%
                Arguments.of(false, true, false, 800),

                // 조조 + 청소년 (원가 기준 각각)
                Arguments.of(true, true, false, 700),

                // 카드 할인만 (최종 금액 기준 5%)
                Arguments.of(false, false, true, 950),

                // 조조 + 카드
                // 1000 - 100 = 900 → 900 - 45 = 855
                Arguments.of(true, false, true, 855),

                // 청소년 + 카드
                // 1000 - 200 = 800 → 800 - 40 = 760
                Arguments.of(false, true, true, 760),

                // 조조 + 청소년 + 카드
                // 1000 - 100 - 200 = 700 → 700 - 35 = 665
                Arguments.of(true, true, true, 665)
        );
    }
}
