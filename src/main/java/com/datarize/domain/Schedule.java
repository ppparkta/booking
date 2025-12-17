package com.datarize.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "schedule")
public class Schedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "show_date", nullable = false)
    private LocalDate showDate;

    @Column(name = "show_time", nullable = false)
    private LocalTime showTime;

    @Column(name = "early_bird", nullable = false)
    private boolean earlyBird;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "show_id", nullable = false)
    private Show show;

    protected Schedule() {
    }

    public Schedule(LocalDate showDate, LocalTime showTime, boolean earlyBird, Show show) {
        this.showDate = showDate;
        this.showTime = showTime;
        this.earlyBird = earlyBird;
        this.show = show;
    }

    public boolean isEarlyBird() {
        return earlyBird;
    }

    public Long getId() {
        return id;
    }

    public LocalDate getShowDate() {
        return showDate;
    }

    public LocalTime getShowTime() {
        return showTime;
    }

    public Show getShow() {
        return show;
    }

    public LocalDateTime getStartDateTime() {
        return LocalDateTime.of(showDate, showTime);
    }

    public void forceStartInPast() {
        this.showDate = LocalDate.now().minusDays(1);
        this.showTime = LocalTime.of(0, 0);
    }
}
