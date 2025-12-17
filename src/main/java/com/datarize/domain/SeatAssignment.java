package com.datarize.domain;

import com.datarize.domain.seat.SeatStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "seat_assignment",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"seat_id", "schedule_id"}
        )
)
public class SeatAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private SeatStatus status;

    @Column(name = "hold_group_size", nullable = false)
    private int holdGroupSize;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "hold_expired_at")
    private LocalDateTime holdExpiredAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seat_id", nullable = false)
    private Seat seat;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schedule_id", nullable = false)
    private Schedule schedule;

    protected SeatAssignment() {
    }

    public SeatAssignment(Schedule schedule, Seat seat, SeatStatus status) {
        this.schedule = schedule;
        this.seat = seat;
        this.status = status;
        this.userId = null;
        this.holdExpiredAt = defaultHoldExpiredAt(status);
    }

    private LocalDateTime defaultHoldExpiredAt(SeatStatus status) {
        if (status == SeatStatus.HOLD) {
            return LocalDateTime.now().plusMinutes(5);
        }
        return LocalDateTime.of(2099, 12, 31, 23, 59, 59);
    }

    public void hold(Long userId, int holdGroupSize, LocalDateTime now) {
        if (status != SeatStatus.AVAILABLE) {
            throw new IllegalStateException("이미 선택된 좌석");
        }
        this.status = SeatStatus.HOLD;
        this.userId = userId;
        this.holdGroupSize = holdGroupSize;
        this.holdExpiredAt = now.plusMinutes(5);
    }

    public void releaseIfExpired(LocalDateTime now) {
        if (status == SeatStatus.HOLD && holdExpiredAt.isBefore(now)) {
            this.status = SeatStatus.AVAILABLE;
            this.userId = null;
            this.holdExpiredAt = null;
        }
    }

    public void releaseImmediately() {
        this.status = SeatStatus.AVAILABLE;
        this.userId = null;
        this.holdExpiredAt = LocalDateTime.of(2099, 12, 31, 23, 59, 59);
    }

    public void reserve() {
        this.status = SeatStatus.RESERVED;
    }

    public Long getId() {
        return id;
    }

    public Seat getSeat() {
        return seat;
    }

    public Schedule getSchedule() {
        return schedule;
    }

    public SeatStatus getStatus() {
        return status;
    }

    public Long getUserId() {
        return userId;
    }

    public LocalDateTime getHoldExpiredAt() {
        return holdExpiredAt;
    }

    public int getHoldGroupSize() {
        return holdGroupSize;
    }
}
