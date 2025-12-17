package com.datarize.repository;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

import com.datarize.domain.CardCompany;
import com.datarize.domain.Reservation;
import com.datarize.domain.ReservationStatus;
import com.datarize.domain.Schedule;
import com.datarize.domain.seat.Seat;
import com.datarize.domain.seat.SeatAssignment;
import com.datarize.domain.Show;
import com.datarize.domain.User;
import com.datarize.domain.seat.SeatGrade;
import com.datarize.domain.seat.SeatPrice;
import com.datarize.domain.seat.SeatStatus;
import com.datarize.domain.seat.SeatType;
import com.datarize.dto.request.ReservationCancelRequest;
import com.datarize.dto.request.ReservationRequest;
import com.datarize.dto.response.ReservationResponse;
import com.datarize.exception.custom.InvalidRequestException;
import com.datarize.exception.custom.NotFoundException;
import com.datarize.service.ReservationService;
import com.datarize.service.payment.FakePaymentProcessor;
import com.datarize.service.payment.PaymentResult;
import com.datarize.service.price.DefaultPriceCalculator;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import({
        ReservationService.class,
        DefaultPriceCalculator.class,
        FakePaymentProcessor.class
})
class ReservationServiceTest {

    @Autowired
    ReservationService reservationService;

    @Autowired
    UserRepository userRepository;

    @Autowired
    ScheduleRepository scheduleRepository;

    @Autowired
    ShowRepository showRepository;

    @Autowired
    SeatRepository seatRepository;

    @Autowired
    SeatAssignmentRepository seatAssignmentRepository;

    @Autowired
    ReservationRepository reservationRepository;

    @Autowired
    FakePaymentProcessor paymentProcessor;

    @BeforeEach
    void setUp() {
        paymentProcessor.reset();
    }

    Long createUser(LocalDate birthDate) {
        return userRepository.save(new User("user", birthDate)).getId();
    }

    Schedule createSchedule(boolean earlyBird) {
        Show show = showRepository.save(
                new Show("공연", new SeatPrice(1000, 1000, 1000, 1000))
        );
        return scheduleRepository.save(
                new Schedule(
                        LocalDate.now().plusDays(1),
                        LocalTime.of(10, 0),
                        earlyBird,
                        show
                )
        );
    }

    List<SeatAssignment> holdSeats(Long scheduleId, Long userId, int count) {
        Schedule schedule = scheduleRepository.findById(scheduleId).orElseThrow();
        LocalDateTime now = LocalDateTime.now();
        List<SeatAssignment> seats = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            Seat seat = seatRepository.save(
                    new Seat(1, i + 1, SeatGrade.VIP, SeatType.NORMAL)
            );
            SeatAssignment sa = seatAssignmentRepository.save(
                    new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE)
            );
            seats.add(sa);
        }

        seats.forEach(sa -> sa.hold(userId, count, now));
        return seats;
    }

    @Nested
    @DisplayName("예약 성공")
    class ReserveSuccess {

        @Test
        @DisplayName("정상 예약 시 좌석이 예약 상태가 된다")
        void reserve_success() {
            // given
            Long userId = createUser(LocalDate.now().minusYears(18));
            Schedule schedule = createSchedule(true);
            holdSeats(schedule.getId(), userId, 1);

            ReservationRequest request =
                    new ReservationRequest(userId, schedule.getId(), CardCompany.SHINHAN);

            // when
            ReservationResponse response =
                    reservationService.reserve(request);

            // then
            List<SeatAssignment> seats = seatAssignmentRepository.findAll();

            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(response.originalPrice()).isEqualTo(1000);
                softly.assertThat(response.finalPrice()).isEqualTo(665);
                softly.assertThat(paymentProcessor.called).isTrue();
                softly.assertThat(seats)
                        .allMatch(sa -> sa.getStatus() == SeatStatus.RESERVED);
            });
        }
    }

    @Nested
    @DisplayName("예약 실패")
    class ReserveFail {

        @Test
        @DisplayName("존재하지 않는 사용자는 예약할 수 없다")
        void user_not_found() {
            // given
            ReservationRequest request =
                    new ReservationRequest(999L, 1L, CardCompany.OTHER);

            // when & then
            assertThatThrownBy(() -> reservationService.reserve(request))
                    .isInstanceOf(NotFoundException.class);
        }

        @Test
        @DisplayName("HOLD 좌석이 없으면 예약할 수 없다")
        void no_hold_seat() {
            // given
            Long userId = createUser(LocalDate.now().minusYears(20));
            Schedule schedule = createSchedule(false);

            ReservationRequest request =
                    new ReservationRequest(userId, schedule.getId(), CardCompany.OTHER);

            // when & then
            assertThatThrownBy(() -> reservationService.reserve(request))
                    .isInstanceOf(InvalidRequestException.class);
        }

        @Test
        @DisplayName("만료된 HOLD 좌석은 예약할 수 없다")
        void hold_expired() {
            // given
            Long userId = createUser(LocalDate.now().minusYears(20));
            Schedule schedule = createSchedule(false);
            List<SeatAssignment> seats = holdSeats(schedule.getId(), userId, 1);
            seats.get(0).releaseIfExpired(LocalDateTime.now().plusMinutes(6));

            ReservationRequest request =
                    new ReservationRequest(userId, schedule.getId(), CardCompany.OTHER);

            // when & then
            assertThatThrownBy(() -> reservationService.reserve(request))
                    .isInstanceOf(InvalidRequestException.class);
        }

        @Test
        @DisplayName("결제 실패 시 좌석은 즉시 해제된다")
        void payment_fail_releases_seat() {
            // given
            Long userId = createUser(LocalDate.now().minusYears(20));
            Schedule schedule = createSchedule(false);
            holdSeats(schedule.getId(), userId, 1);
            paymentProcessor.willReturn(PaymentResult.failPay("카드 오류"));

            ReservationRequest request =
                    new ReservationRequest(userId, schedule.getId(), CardCompany.OTHER);

            // when
            assertThatThrownBy(() -> reservationService.reserve(request))
                    .isInstanceOf(InvalidRequestException.class);

            // then
            SeatAssignment sa = seatAssignmentRepository.findAll().get(0);
            assertThat(sa.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
        }
    }

    @Nested
    @DisplayName("예약 취소")
    class CancelReservation {

        Long userId;
        Schedule schedule;
        Reservation reservation;
        SeatAssignment seat;

        @BeforeEach
        void init() {
            userId = createUser(LocalDate.now().minusYears(20));

            schedule = scheduleRepository.save(
                    new Schedule(
                            LocalDate.now().plusDays(1),
                            LocalTime.of(20, 0),
                            false,
                            showRepository.save(
                                    new Show("공연", new SeatPrice(1000, 1000, 1000, 1000))
                            )
                    )
            );

            reservation = reservationRepository.save(
                    new Reservation(userId, schedule)
            );

            Seat seatEntity = seatRepository.save(
                    new Seat(1, 1, SeatGrade.VIP, SeatType.NORMAL)
            );

            seat = seatAssignmentRepository.save(
                    new SeatAssignment(schedule, seatEntity, SeatStatus.AVAILABLE)
            );
            seat.hold(userId, 1, LocalDateTime.now());
            seat.reserve(reservation);
        }

        @Test
        @DisplayName("정상 예약은 취소할 수 있다")
        void cancel_success() {
            // when
            reservationService.cancel(
                    reservation.getId(),
                    new ReservationCancelRequest(userId)
            );

            // then
            Reservation cancelled =
                    reservationRepository.findById(reservation.getId()).get();
            SeatAssignment released =
                    seatAssignmentRepository.findById(seat.getId()).get();

            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(cancelled.getStatus())
                        .isEqualTo(ReservationStatus.CANCELLED);
                softly.assertThat(released.getStatus())
                        .isEqualTo(SeatStatus.AVAILABLE);
                softly.assertThat(released.getReservation()).isNull();
            });
        }

        @Test
        @DisplayName("본인 예약이 아니면 취소할 수 없다")
        void cancel_not_owner() {
            // given
            Long otherUser = createUser(LocalDate.now().minusYears(20));

            // when & then
            assertThatThrownBy(() ->
                    reservationService.cancel(
                            reservation.getId(),
                            new ReservationCancelRequest(otherUser)
                    )
            ).isInstanceOf(InvalidRequestException.class);
        }

        @Test
        @DisplayName("공연 시작 이후에는 취소할 수 없다")
        void cancel_after_show_started() {
            // given
            schedule.forceStartInPast();

            // when & then
            assertThatThrownBy(() ->
                    reservationService.cancel(
                            reservation.getId(),
                            new ReservationCancelRequest(userId)
                    )
            ).isInstanceOf(InvalidRequestException.class);
        }

        @Test
        @DisplayName("이미 취소된 예약은 다시 취소할 수 없다")
        void cancel_twice() {
            // given
            reservation.cancel(LocalDateTime.now());

            // when & then
            assertThatThrownBy(() ->
                    reservationService.cancel(
                            reservation.getId(),
                            new ReservationCancelRequest(userId)
                    )
            ).isInstanceOf(InvalidRequestException.class);
        }
    }
}
