package com.datarize.service;

import com.datarize.domain.seat.Seat;
import com.datarize.domain.seat.SeatAssignment;
import com.datarize.dto.request.SeatHoldRequest;
import com.datarize.exception.custom.InvalidRequestException;
import com.datarize.exception.custom.NotFoundException;
import com.datarize.exception.custom.SeatUnavailableException;
import com.datarize.repository.ScheduleRepository;
import com.datarize.repository.SeatAssignmentRepository;
import com.datarize.repository.SeatRepository;
import com.datarize.repository.UserRepository;
import com.datarize.service.redis.SeatHoldRedisService;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

import com.datarize.domain.seat.SeatType;

@Service
public class SeatHoldService {

    private static final int COUPLE_LEFT_COL = 19;
    private static final int COUPLE_RIGHT_COL = 20;

    private final SeatRepository seatRepository;
    private final SeatAssignmentRepository seatAssignmentRepository;
    private final ScheduleRepository scheduleRepository;
    private final UserRepository userRepository;
    private final SeatHoldRedisService seatHoldRedisService;
    private SeatHoldService self;

    public SeatHoldService(SeatRepository seatRepository, SeatAssignmentRepository seatAssignmentRepository,
                           ScheduleRepository scheduleRepository, UserRepository userRepository,
                           SeatHoldRedisService seatHoldRedisService) {
        this.seatRepository = seatRepository;
        this.seatAssignmentRepository = seatAssignmentRepository;
        this.scheduleRepository = scheduleRepository;
        this.userRepository = userRepository;
        this.seatHoldRedisService = seatHoldRedisService;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setSelf(SeatHoldService self) {
        this.self = self;
    }

    /**
     * 좌석 홀딩
     */
    public void hold(Long scheduleId, SeatHoldRequest request) {
        validateHoldRequest(scheduleId, request);

        seatHoldRedisService.releaseUserHolds(scheduleId, request.userId());

        boolean holdSuccess = seatHoldRedisService.holdSeats(scheduleId, request.userId(), request.seatIds());
        if (!holdSuccess) {
            throw new SeatUnavailableException("이미 선택된 좌석이 포함되어 있습니다.");
        }

        // 여기부터 트랜잭션 시작함
        try {
            self.syncHoldToDatabaseWithTransaction(scheduleId, request.userId(), request.seatIds());
        } catch (Exception e) {
            seatHoldRedisService.releaseSeats(scheduleId, request.seatIds());
            throw new SeatUnavailableException("유효하지 않은 좌석이 포함되어 있습니다.");
        }
    }

    @Transactional
    public void syncHoldToDatabaseWithTransaction(Long scheduleId, Long userId, List<Long> seatIds) {
        LocalDateTime now = LocalDateTime.now();

        List<SeatAssignment> previousHolds = seatAssignmentRepository.findUserHolds(scheduleId, userId);
        previousHolds.forEach(SeatAssignment::releaseImmediately);

        List<SeatAssignment> assignments = seatAssignmentRepository.findAllByScheduleIdAndSeatIdIn(scheduleId, seatIds);

        if (assignments.size() != seatIds.size()) {
            throw new InvalidRequestException("존재하지 않는 좌석이 포함되어 있습니다.");
        }

        int groupSize = seatIds.size();
        assignments.forEach(assignment -> assignment.hold(userId, groupSize, now));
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

}
