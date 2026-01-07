package com.datarize.repository;

import static jakarta.persistence.LockModeType.PESSIMISTIC_WRITE;

import com.datarize.domain.seat.SeatAssignment;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface SeatAssignmentRepository extends JpaRepository<SeatAssignment, Long> {

    @Query("""
                SELECT sa
                FROM SeatAssignment sa
                JOIN FETCH sa.seat s
                JOIN FETCH sa.schedule sc
                JOIN FETCH sc.show sh
                WHERE sc.id = :scheduleId
            """)
    List<SeatAssignment> findAllByScheduleId(Long scheduleId);

    @Lock(PESSIMISTIC_WRITE)
    @Query("""
                SELECT sa
                FROM SeatAssignment sa
                WHERE sa.schedule.id = :scheduleId AND sa.seat.id IN :seatIds
            """)
    List<SeatAssignment> findAllForUpdate(Long scheduleId, List<Long> seatIds);

    @Query("""
                SELECT sa
                FROM SeatAssignment sa
                WHERE sa.schedule.id = :scheduleId AND sa.seat.id IN :seatIds
            """)
    List<SeatAssignment> findAllByScheduleIdAndSeatIdIn(Long scheduleId, List<Long> seatIds);

    @Lock(PESSIMISTIC_WRITE)
    @Query("""
                SELECT sa
                FROM SeatAssignment sa
                WHERE sa.schedule.id = :scheduleId AND sa.userId = :userId AND sa.status = 'HOLD'
            """)
    List<SeatAssignment> findUserHoldsForUpdate(
            @Param("scheduleId") Long scheduleId,
            @Param("userId") Long userId
    );

    @Query("""
                SELECT sa
                FROM SeatAssignment sa
                WHERE sa.schedule.id = :scheduleId AND sa.userId = :userId AND sa.status = 'HOLD'
            """)
    List<SeatAssignment> findUserHolds(
            @Param("scheduleId") Long scheduleId,
            @Param("userId") Long userId
    );

    @Query("""
                SELECT sa
                FROM SeatAssignment sa
                WHERE sa.status = 'HOLD' AND sa.holdExpiredAt < :now
            """)
    List<SeatAssignment> findExpiredHolds(LocalDateTime now);

    List<SeatAssignment> findAllByReservationId(Long reservationId);

    SeatAssignment findBySeatId(Long id);
}
