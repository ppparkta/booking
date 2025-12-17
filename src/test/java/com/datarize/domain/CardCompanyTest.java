package com.datarize.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CardCompanyTest {

    @Test
    @DisplayName("제휴 카드사는 파트너이다.")
    void partnerCompanies() {
        // given
        // when
        // then
        assertThat(CardCompany.SHINHAN.isPartner()).isTrue();
        assertThat(CardCompany.KB.isPartner()).isTrue();
        assertThat(CardCompany.WOORI.isPartner()).isTrue();
    }

    @Test
    @DisplayName("제휴 카드사가 아니면 파트너가 아니다")
    void nonPartnerCompany() {
        // given
        // when
        // then
        assertThat(CardCompany.OTHER.isPartner()).isFalse();
    }
}
