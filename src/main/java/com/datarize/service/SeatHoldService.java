package com.datarize.service;

import com.datarize.domain.SeatAssignment;
import com.datarize.domain.SeatStatus;
import com.datarize.repository.SeatAssignmentRepository;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class SeatHoldService {

    private final SeatAssignmentRepository seatAssignmentRepository;

    public SeatHoldService(SeatAssignmentRepository seatAssignmentRepository) {
        this.seatAssignmentRepository = seatAssignmentRepository;
    }

    @Transactional
    public void holdSeats(
            Long userId,
            Long scheduleId,
            List<Long> seatIds
    ) {
        List<SeatAssignment> prev = seatAssignmentRepository.findByScheduleIdAndUserIdAndStatus(scheduleId, userId, SeatStatus.HOLD);
        prev.forEach(sa -> sa.releaseIfExpired(LocalDateTime.MIN));

        if (seatIds.size() > 5) {
            throw new IllegalArgumentException("최대 5석");
        }

        var assignments =
                seatAssignmentRepository.findForUpdate(scheduleId, seatIds);

        if (assignments.size() != seatIds.size()) {
            throw new IllegalArgumentException("좌석 불일치");
        }

        validateCoupleSeat(assignments);

        var now = LocalDateTime.now();
        assignments.forEach(sa -> {
            sa.releaseIfExpired(now);
            sa.hold(userId, now);
        });
    }

    private void validateCoupleSeat(List<SeatAssignment> list) {
        Map<Integer, List<SeatAssignment>> byRow =
                list.stream().collect(Collectors.groupingBy(
                        sa -> sa.getSeat().getRowNo()
                ));

        byRow.values().forEach(rowSeats -> {
            boolean hasCouple =
                    rowSeats.stream().anyMatch(sa -> sa.getSeat().isCouple());
            if (hasCouple && rowSeats.size() != 2) {
                throw new IllegalArgumentException("커플석은 2석 필수");
            }
        });
    }
}
