package com.datarize.domain;

import com.datarize.domain.seat.SeatPrice;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "`show`")
public class Show {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false)
    private String title;

    @Embedded
    private SeatPrice seatPrice;

    protected Show() {
    }

    public Show(String title, SeatPrice seatPrice) {
        this.title = title;
        this.seatPrice = seatPrice;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public SeatPrice getSeatPrice() {
        return seatPrice;
    }
}
