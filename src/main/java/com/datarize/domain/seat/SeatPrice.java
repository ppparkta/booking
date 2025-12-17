package com.datarize.domain.seat;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class SeatPrice {

    @Column(name = "vip_price")
    private int vip;

    @Column(name = "r_price")
    private int r;

    @Column(name = "s_price")
    private int s;

    @Column(name = "a_price")
    private int a;

    protected SeatPrice() {
    }

    public SeatPrice(int vip, int r, int s, int a) {
        this.vip = vip;
        this.r = r;
        this.s = s;
        this.a = a;
    }

    public int getPrice(SeatGrade grade) {
        return switch (grade) {
            case VIP -> vip;
            case R -> r;
            case S -> s;
            case A -> a;
        };
    }
}
