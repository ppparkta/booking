package com.datarize.domain.seat;

import com.datarize.domain.Reservation;
import com.datarize.domain.Schedule;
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

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reservation_id")
    private Reservation reservation;

    protected SeatAssignment() {
    }

    public SeatAssignment(Schedule schedule, Seat seat, SeatStatus status) {
        this.schedule = schedule;
        this.seat = seat;
        this.status = status;
        this.userId = null;
        this.holdGroupSize = 0;
        this.holdExpiredAt = null;
        this.reservation = null;
    }

    public void hold(Long userId, int holdGroupSize, LocalDateTime now) {
        if (status != SeatStatus.AVAILABLE) {
            throw new IllegalStateException("이미 선택된 좌석");
        }
        this.status = SeatStatus.HOLD;
        this.userId = userId;
        this.holdGroupSize = holdGroupSize;
        this.holdExpiredAt = now.plusMinutes(5);
        this.reservation = null;
    }

    public void releaseIfExpired(LocalDateTime now) {
        if (status == SeatStatus.HOLD && holdExpiredAt.isBefore(now)) {
            clearToAvailable();
        }
    }

    public void releaseImmediately() {
        clearToAvailable();
    }

    public void reserve(Reservation reservation) {
        if (status != SeatStatus.HOLD) {
            throw new IllegalStateException("HOLD 상태의 좌석만 예약할 수 있습니다.");
        }
        this.status = SeatStatus.RESERVED;
        this.reservation = reservation;
        this.userId = null;
        this.holdGroupSize = 0;
        this.holdExpiredAt = null;
    }

    public void cancel() {
        if (status != SeatStatus.RESERVED) {
            throw new IllegalStateException("예약된 좌석만 취소할 수 있습니다.");
        }
        clearToAvailable();
    }

    private void clearToAvailable() {
        this.status = SeatStatus.AVAILABLE;
        this.userId = null;
        this.holdGroupSize = 0;
        this.holdExpiredAt = null;
        this.reservation = null;
    }

    public Long getId() {
        return id;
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

    public Seat getSeat() {
        return seat;
    }

    public Schedule getSchedule() {
        return schedule;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public void forceAssignReservation(Reservation reservation) {
        this.reservation = reservation;
    }
}
