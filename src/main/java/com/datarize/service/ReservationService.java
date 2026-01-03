package com.datarize.service;

import com.datarize.domain.Reservation;
import com.datarize.domain.Schedule;
import com.datarize.domain.seat.SeatAssignment;
import com.datarize.domain.seat.SeatStatus;
import com.datarize.dto.request.ReservationCancelRequest;
import com.datarize.dto.request.ReservationRequest;
import com.datarize.dto.response.ReservationResponse;
import com.datarize.exception.custom.InvalidRequestException;
import com.datarize.exception.custom.NotFoundException;
import com.datarize.repository.ReservationRepository;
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
    private final ReservationRepository reservationRepository;

    public ReservationService(
            PriceCalculator priceCalculator,
            PaymentProcessor paymentProcessor,
            UserRepository userRepository,
            ScheduleRepository scheduleRepository,
            SeatAssignmentRepository seatAssignmentRepository,
            ReservationRepository reservationRepository
    ) {
        this.priceCalculator = priceCalculator;
        this.paymentProcessor = paymentProcessor;
        this.userRepository = userRepository;
        this.scheduleRepository = scheduleRepository;
        this.seatAssignmentRepository = seatAssignmentRepository;
        this.reservationRepository = reservationRepository;
    }

    @Transactional
    public ReservationResponse reserve(ReservationRequest request) {
        Schedule schedule = validateUserAndSchedule(request);

        List<SeatAssignment> seats = loadAndValidateHoldSeats(request);
        PriceResult price = calculatePrice(seats, request);

        payOrRelease(request, price, seats);

        Reservation reservation = createReservation(request, schedule);
        reserveSeats(seats, reservation);

        return new ReservationResponse(
                price.originalPrice(),
                price.finalPrice()
        );
    }

    @Transactional
    public void cancel(Long reservationId, ReservationCancelRequest request) {
        Reservation reservation = loadReservation(reservationId);
        validateOwnership(reservation, request.userId());

        cancelReservation(reservation);
        releaseSeats(reservationId);
    }

    private Schedule validateUserAndSchedule(ReservationRequest request) {
        validateUser(request.userId());
        return validateSchedule(request.scheduleId());
    }

    private List<SeatAssignment> loadAndValidateHoldSeats(ReservationRequest request) {
        List<SeatAssignment> seats =
                seatAssignmentRepository.findUserHoldsForUpdate(
                        request.scheduleId(),
                        request.userId()
                );

        validateHoldSeats(seats);
        return seats;
    }

    private void validateHoldSeats(List<SeatAssignment> seats) {
        if (seats.isEmpty()) {
            throw new InvalidRequestException("임시 배정된 좌석이 없습니다.");
        }

        int expectedGroupSize = seats.getFirst().getHoldGroupSize();
        if (seats.size() != expectedGroupSize) {
            throw new InvalidRequestException("임시 배정된 좌석을 모두 예약해야 합니다.");
        }

        if (seats.stream().anyMatch(sa -> sa.getStatus() != SeatStatus.HOLD)) {
            throw new InvalidRequestException("임시 배정 상태가 아닌 좌석이 포함되어 있습니다.");
        }
    }

    private PriceResult calculatePrice(
            List<SeatAssignment> seats,
            ReservationRequest request
    ) {
        int originalPrice = seats.stream()
                .mapToInt(sa ->
                        sa.getSchedule()
                                .getShow()
                                .getSeatPrice()
                                .getPrice(sa.getSeat().getGrade())
                )
                .sum();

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

    private void payOrRelease(
            ReservationRequest request,
            PriceResult price,
            List<SeatAssignment> seats
    ) {
        PaymentResult result = paymentProcessor.pay(
                new PaymentRequest(
                        request.userId(),
                        price.finalPrice(),
                        request.cardCompany()
                )
        );

        if (!result.success()) {
            seats.forEach(SeatAssignment::releaseImmediately);
            throw new InvalidRequestException("결제 실패");
        }
    }

    private Reservation createReservation(
            ReservationRequest request,
            Schedule schedule
    ) {
        return reservationRepository.save(
                new Reservation(request.userId(), schedule)
        );
    }

    private void reserveSeats(
            List<SeatAssignment> seats,
            Reservation reservation
    ) {
        seats.forEach(seat -> seat.reserve(reservation));
    }

    private Reservation loadReservation(Long reservationId) {
        return reservationRepository.findById(reservationId)
                .orElseThrow(() -> new NotFoundException("예약이 존재하지 않습니다."));
    }

    private void validateOwnership(Reservation reservation, Long userId) {
        if (!reservation.getUserId().equals(userId)) {
            throw new InvalidRequestException("본인 예약만 취소할 수 있습니다.");
        }
    }

    private void cancelReservation(Reservation reservation) {
        reservation.cancel(LocalDateTime.now());
    }

    private void releaseSeats(Long reservationId) {
        seatAssignmentRepository.findAllByReservationId(reservationId)
                .forEach(SeatAssignment::cancel);
    }

    private void validateUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("존재하지 않는 사용자입니다.");
        }
    }

    private Schedule validateSchedule(Long scheduleId) {
        return scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new NotFoundException("존재하지 않는 회차입니다."));
    }

    private boolean isYouth(Long userId) {
        return userRepository.findById(userId)
                .map(u ->
                        Period.between(
                                u.getBirthDate(),
                                LocalDate.now()
                        ).getYears() < 19
                )
                .orElse(false);
    }
}
