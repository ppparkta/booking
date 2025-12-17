package com.datarize.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.datarize.domain.seat.SeatGrade;
import com.datarize.domain.seat.SeatPrice;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SeatPriceTest {

    @Test
    @DisplayName("VIP 좌석 등급을 요청하면 VIP 가격을 반환한다")
    void getPrice_vipGrade_returnsVipPrice() {
        // given
        SeatPrice seatPrice = new SeatPrice(150_000, 120_000, 90_000, 60_000);

        // when
        int price = seatPrice.getPrice(SeatGrade.VIP);

        // then
        assertThat(price).isEqualTo(150_000);
    }

    @Test
    @DisplayName("R 좌석 등급을 요청하면 R 가격을 반환한다")
    void getPrice_rGrade_returnsRPrice() {
        // given
        SeatPrice seatPrice = new SeatPrice(150_000, 120_000, 90_000, 60_000);

        // when
        int price = seatPrice.getPrice(SeatGrade.R);

        // then
        assertThat(price).isEqualTo(120_000);
    }

    @Test
    @DisplayName("S 좌석 등급을 요청하면 S 가격을 반환한다")
    void getPrice_sGrade_returnsSPrice() {
        // given
        SeatPrice seatPrice = new SeatPrice(150_000, 120_000, 90_000, 60_000);

        // when
        int price = seatPrice.getPrice(SeatGrade.S);

        // then
        assertThat(price).isEqualTo(90_000);
    }


    @Test
    @DisplayName("A 좌석 등급을 요청하면 A 가격을 반환한다")
    void getPrice_aGrade_returnsAPrice() {
        // given
        SeatPrice seatPrice = new SeatPrice(150_000, 120_000, 90_000, 60_000);

        // when
        int price = seatPrice.getPrice(SeatGrade.A);

        // then
        assertThat(price).isEqualTo(60_000);
    }
}
