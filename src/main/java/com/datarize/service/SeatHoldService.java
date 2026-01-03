package com.datarize.service;

import com.datarize.domain.seat.Seat;
import com.datarize.domain.seat.SeatAssignment;
import com.datarize.domain.seat.SeatStatus;
import com.datarize.domain.seat.SeatType;
import com.datarize.dto.request.SeatHoldRequest;
import com.datarize.exception.custom.InvalidRequestException;
import com.datarize.exception.custom.NotFoundException;
import com.datarize.exception.custom.SeatUnavailableException;
import com.datarize.repository.ScheduleRepository;
import com.datarize.repository.SeatAssignmentRepository;
import com.datarize.repository.SeatRepository;
import com.datarize.repository.UserRepository;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class SeatHoldService {

    private static final int COUPLE_LEFT_COL = 19;
    private static final int COUPLE_RIGHT_COL = 20;

    private final SeatRepository seatRepository;
    private final SeatAssignmentRepository seatAssignmentRepository;
    private final ScheduleRepository scheduleRepository;
    private final UserRepository userRepository;

    public SeatHoldService(SeatRepository seatRepository, SeatAssignmentRepository seatAssignmentRepository,
                           ScheduleRepository scheduleRepository, UserRepository userRepository) {
        this.seatRepository = seatRepository;
        this.seatAssignmentRepository = seatAssignmentRepository;
        this.scheduleRepository = scheduleRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void hold(Long scheduleId, SeatHoldRequest request) {
        validateHoldRequest(scheduleId, request);
        List<SeatAssignment> targets = loadHoldableSeats(scheduleId, request.seatIds());

        replacePreviousHolds(scheduleId, request.userId());
        holdSeats(targets, request.userId());
    }

    private void validateHoldRequest(Long scheduleId, SeatHoldRequest request) {
        validateSchedule(scheduleId);
        validateUser(request.userId());
        validateSeatCount(request.seatIds());
        validateCoupleSeatRule(request.seatIds());
    }

    private void validateSchedule(Long scheduleId) {
        if (!scheduleRepository.existsById(scheduleId)) {
            throw new NotFoundException("존재하지 않는 회차입니다.");
        }
    }

    private void validateUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("존재하지 않는 사용자입니다.");
        }
    }

    private void validateSeatCount(List<Long> seatIds) {
        Set<Long> distinct = new HashSet<>(seatIds);

        if (distinct.isEmpty() || distinct.size() > 5) {
            throw new InvalidRequestException("좌석은 1~5개까지 선택 가능합니다.");
        }
    }

    private void validateCoupleSeatRule(List<Long> seatIds) {
        List<Seat> coupleSeats = seatRepository.findAllById(seatIds).stream()
                .filter(seat -> seat.getType() == SeatType.COUPLE)
                .toList();

        if (coupleSeats.isEmpty()) {
            return;
        }

        Map<Integer, List<Seat>> coupleSeatsByRow = coupleSeats.stream()
                .collect(Collectors.groupingBy(Seat::getRowNo));

        coupleSeatsByRow.values()
                .forEach(this::validateCoupleSeatPair);
    }

    private void validateCoupleSeatPair(List<Seat> seatsInSameRow) {
        List<Integer> columns = seatsInSameRow.stream()
                .map(Seat::getColNo)
                .sorted()
                .toList();

        boolean isValidCouplePair = columns.size() == 2 &&
                columns.get(0) == COUPLE_LEFT_COL &&
                columns.get(1) == COUPLE_RIGHT_COL;

        if (!isValidCouplePair) {
            throw new InvalidRequestException("커플석은 같은 행의 19·20열을 반드시 함께 선택해야 합니다.");
        }
    }

    private List<SeatAssignment> loadHoldableSeats(Long scheduleId, List<Long> seatIds) {
        List<SeatAssignment> assignments = seatAssignmentRepository.findAllForUpdate(scheduleId, seatIds);

        validateSeatExistence(assignments, seatIds);
        validateSeatAvailability(assignments);

        return assignments;
    }

    private void validateSeatExistence(List<SeatAssignment> assignments, List<Long> seatIds) {
        if (assignments.size() != seatIds.size()) {
            throw new InvalidRequestException("존재하지 않는 좌석이 포함되어 있습니다.");
        }
    }

    private void validateSeatAvailability(List<SeatAssignment> assignments) {
        LocalDateTime now = LocalDateTime.now();

        for (SeatAssignment sa : assignments) {
            sa.releaseIfExpired(now);

            if (sa.getStatus() != SeatStatus.AVAILABLE) {
                throw new SeatUnavailableException("이미 선택된 좌석이 포함되어 있습니다.");
            }
        }
    }

    private void replacePreviousHolds(Long scheduleId, Long userId) {
        seatAssignmentRepository.findUserHoldsForUpdate(scheduleId, userId)
                .forEach(SeatAssignment::releaseImmediately);
    }

    private void holdSeats(List<SeatAssignment> seats, Long userId) {
        LocalDateTime now = LocalDateTime.now();
        int groupSize = seats.size();

        seats.forEach(seat -> {
            seat.hold(userId, groupSize, now);
        });
    }
}
