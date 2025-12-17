package com.datarize.service;

import com.datarize.domain.seat.SeatAssignment;
import com.datarize.repository.SeatAssignmentRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SeatHoldExpireScheduler {

    private final SeatAssignmentRepository seatAssignmentRepository;

    public SeatHoldExpireScheduler(SeatAssignmentRepository seatAssignmentRepository) {
        this.seatAssignmentRepository = seatAssignmentRepository;
    }

    @Transactional
    @Scheduled(fixedDelay = 30_000)
    public void releaseExpiredHolds() {
        LocalDateTime now = LocalDateTime.now();
        List<SeatAssignment> expired = seatAssignmentRepository.findExpiredHolds(now);
        expired.forEach(SeatAssignment::releaseImmediately);
    }
}
