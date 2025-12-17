package com.datarize.domain;

import java.util.Set;

public enum CardCompany {

    SHINHAN,
    KB,
    WOORI,
    OTHER;

    private static final Set<CardCompany> PARTNERS = Set.of(SHINHAN, KB, WOORI);

    public boolean isPartner() {
        return PARTNERS.contains(this);
    }
}
