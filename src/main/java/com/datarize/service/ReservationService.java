package com.datarize.service;

import com.datarize.domain.SeatAssignment;
import com.datarize.domain.seat.SeatStatus;
import com.datarize.dto.request.ReservationRequest;
import com.datarize.dto.response.ReservationResponse;
import com.datarize.exception.custom.InvalidRequestException;
import com.datarize.exception.custom.NotFoundException;
import com.datarize.repository.ScheduleRepository;
import com.datarize.repository.SeatAssignmentRepository;
import com.datarize.repository.UserRepository;
import com.datarize.service.payment.PaymentProcessor;
import com.datarize.service.payment.PaymentRequest;
import com.datarize.service.payment.PaymentResult;
import com.datarize.service.price.PriceCalculator;
import com.datarize.service.price.PriceResult;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationService {

    private final PriceCalculator priceCalculator;
    private final PaymentProcessor paymentProcessor;
    private final UserRepository userRepository;
    private final ScheduleRepository scheduleRepository;
    private final SeatAssignmentRepository seatAssignmentRepository;

    public ReservationService(
            UserRepository userRepository,
            ScheduleRepository scheduleRepository,
            SeatAssignmentRepository seatAssignmentRepository,
            PriceCalculator priceCalculator,
            PaymentProcessor paymentProcessor
    ) {
        this.userRepository = userRepository;
        this.scheduleRepository = scheduleRepository;
        this.seatAssignmentRepository = seatAssignmentRepository;
        this.priceCalculator = priceCalculator;
        this.paymentProcessor = paymentProcessor;
    }

    @Transactional
    public ReservationResponse reserve(ReservationRequest request) {
        validateRequest(request);
        List<SeatAssignment> seats = findAndValidateHoldSeats(request);
        PriceResult priceResult = calculateFinalPrice(seats, request);

        processPayment(request, priceResult, seats);
        reserveSeats(seats);

        return new ReservationResponse(
                priceResult.originalPrice(),
                priceResult.finalPrice()
        );
    }

    private void validateRequest(ReservationRequest request) {
        validateUser(request.userId());
        validateSchedule(request.scheduleId());
    }

    private void validateUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("존재하지 않는 사용자입니다.");
        }
    }

    private void validateSchedule(Long scheduleId) {
        if (!scheduleRepository.existsById(scheduleId)) {
            throw new NotFoundException("존재하지 않는 회차입니다.");
        }
    }

    private List<SeatAssignment> findAndValidateHoldSeats(ReservationRequest request) {
        List<SeatAssignment> seats =
                seatAssignmentRepository.findUserHolds(
                        request.scheduleId(),
                        request.userId()
                );

        validateHoldSeats(seats);
        validateNotExpired(seats);

        return seats;
    }

    private void validateHoldSeats(List<SeatAssignment> seats) {
        if (seats.isEmpty()) {
            throw new InvalidRequestException("임시 배정된 좌석이 없습니다.");
        }

        validateGroupIntegrity(seats);
        validateHoldStatus(seats);
    }

    private void validateGroupIntegrity(List<SeatAssignment> seats) {
        int expectedGroupSize = seats.getFirst().getHoldGroupSize();
        if (seats.size() != expectedGroupSize) {
            throw new InvalidRequestException("임시 배정된 좌석을 모두 예약해야 합니다.");
        }
    }

    private void validateHoldStatus(List<SeatAssignment> seats) {
        if (seats.stream().anyMatch(sa -> sa.getStatus() != SeatStatus.HOLD)) {
            throw new InvalidRequestException("임시 배정 상태가 아닌 좌석이 포함되어 있습니다.");
        }
    }

    private void validateNotExpired(List<SeatAssignment> seats) {
        LocalDateTime now = LocalDateTime.now();
        if (seats.stream().anyMatch(sa -> sa.getHoldExpiredAt().isBefore(now))) {
            throw new InvalidRequestException("임시 배정이 만료된 좌석이 있습니다.");
        }
    }

    private PriceResult calculateFinalPrice(
            List<SeatAssignment> seats,
            ReservationRequest request
    ) {
        int originalPrice = calculateOriginalPrice(seats);

        boolean earlyBird = seats.getFirst().getSchedule().isEarlyBird();
        boolean youth = isYouth(request.userId());
        boolean cardDiscount = request.cardCompany().isPartner();

        return priceCalculator.calculate(
                originalPrice,
                earlyBird,
                youth,
                cardDiscount
        );
    }

    private int calculateOriginalPrice(List<SeatAssignment> seats) {
        return seats.stream()
                .mapToInt(sa ->
                        sa.getSchedule()
                                .getShow()
                                .getSeatPrice()
                                .getPrice(sa.getSeat().getGrade())
                )
                .sum();
    }

    private boolean isYouth(Long userId) {
        return userRepository.findById(userId)
                .map(user -> {
                    LocalDate birthDate = user.getBirthDate();
                    LocalDate today = LocalDate.now();
                    return Period.between(birthDate, today).getYears() < 19;
                })
                .orElse(false);
    }

    private void processPayment(
            ReservationRequest request,
            PriceResult priceResult,
            List<SeatAssignment> seats
    ) {
        PaymentResult result = paymentProcessor.pay(new PaymentRequest(
                request.userId(),
                priceResult.finalPrice(),
                request.cardCompany()
        ));

        if (!result.success()) {
            releaseSeats(seats);
            throw new InvalidRequestException("결제 실패: " + result.failureReason());
        }
    }

    private void reserveSeats(List<SeatAssignment> seats) {
        seats.forEach(SeatAssignment::reserve);
    }

    private void releaseSeats(List<SeatAssignment> seats) {
        seats.forEach(SeatAssignment::releaseImmediately);
    }
}
