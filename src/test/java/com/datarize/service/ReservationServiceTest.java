package com.datarize.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

import com.datarize.domain.CardCompany;
import com.datarize.domain.Schedule;
import com.datarize.domain.Seat;
import com.datarize.domain.SeatAssignment;
import com.datarize.domain.Show;
import com.datarize.domain.User;
import com.datarize.domain.seat.SeatGrade;
import com.datarize.domain.seat.SeatPrice;
import com.datarize.domain.seat.SeatStatus;
import com.datarize.domain.seat.SeatType;
import com.datarize.dto.request.ReservationRequest;
import com.datarize.dto.response.ReservationResponse;
import com.datarize.exception.custom.InvalidRequestException;
import com.datarize.exception.custom.NotFoundException;
import com.datarize.repository.ScheduleRepository;
import com.datarize.repository.SeatAssignmentRepository;
import com.datarize.repository.SeatRepository;
import com.datarize.repository.ShowRepository;
import com.datarize.repository.UserRepository;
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
        LocalDateTime now = LocalDateTime.now();
        List<SeatAssignment> seats = new ArrayList<>();

        Schedule schedule = scheduleRepository.findById(scheduleId).orElseThrow();

        for (int i = 0; i < count; i++) {
            Seat seat = seatRepository.save(
                    new Seat(1, i + 1, SeatGrade.VIP, SeatType.NORMAL)
            );
            SeatAssignment sa =
                    seatAssignmentRepository.save(
                            new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE)
                    );
            seats.add(sa);
        }

        seats.forEach(sa -> sa.hold(userId, count, now));
        return seats;
    }

    @Nested
    @DisplayName("예약 성공")
    class Success {

        @Test
        @DisplayName("정상 예약 + 할인 적용 + 결제 호출")
        void reserve_success() {
            // given
            Long userId = createUser(LocalDate.now().minusYears(18));
            Schedule schedule = createSchedule(true);
            holdSeats(schedule.getId(), userId, 1);

            ReservationRequest request =
                    new ReservationRequest(
                            userId,
                            schedule.getId(),
                            CardCompany.SHINHAN
                    );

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
    class Fail {

        @Test
        @DisplayName("사용자 없음")
        void userNotFound() {
            // given
            ReservationRequest request =
                    new ReservationRequest(999L, 1L, CardCompany.OTHER);

            // when
            // then
            assertThatThrownBy(() -> reservationService.reserve(request))
                    .isInstanceOf(NotFoundException.class);
        }

        @Test
        @DisplayName("HOLD 좌석 없음")
        void noHoldSeats() {
            // given
            Long userId = createUser(LocalDate.now().minusYears(20));
            Schedule schedule = createSchedule(false);

            ReservationRequest request =
                    new ReservationRequest(
                            userId,
                            schedule.getId(),
                            CardCompany.OTHER
                    );

            // when
            // then
            assertThatThrownBy(() -> reservationService.reserve(request))
                    .isInstanceOf(InvalidRequestException.class);
        }

        @Test
        @DisplayName("HOLD 만료")
        void holdExpired() {
            // given
            Long userId = createUser(LocalDate.now().minusYears(20));
            Schedule schedule = createSchedule(false);
            List<SeatAssignment> seats = holdSeats(schedule.getId(), userId, 1);

            seats.get(0).releaseIfExpired(LocalDateTime.now().plusMinutes(6));

            ReservationRequest request =
                    new ReservationRequest(
                            userId,
                            schedule.getId(),
                            CardCompany.OTHER
                    );

            // when
            // then
            assertThatThrownBy(() -> reservationService.reserve(request))
                    .isInstanceOf(InvalidRequestException.class);
        }
    }

    @Nested
    @DisplayName("부분 예약 불가")
    class PartialReservation {

        @Test
        @DisplayName("임시 배정된 좌석 중 일부만 예약할 수 없다")
        void cannotReservePartialSeats() {
            // given
            Long userId = createUser(LocalDate.now().minusYears(25));
            Schedule schedule = createSchedule(false);

            List<SeatAssignment> seats = holdSeats(schedule.getId(), userId, 2);

            seatAssignmentRepository.flush();
            seatAssignmentRepository.delete(seats.get(1));

            ReservationRequest request =
                    new ReservationRequest(userId, schedule.getId(), CardCompany.OTHER);

            // when
            // then
            assertThatThrownBy(() -> reservationService.reserve(request))
                    .isInstanceOf(InvalidRequestException.class);
        }
    }

    @Nested
    @DisplayName("본인 HOLD 좌석만 예약 가능")
    class OwnershipValidation {

        @Test
        @DisplayName("다른 사용자가 HOLD한 좌석은 예약할 수 없다")
        void cannotReserveOthersHoldSeat() {
            // given
            Long ownerId = createUser(LocalDate.now().minusYears(20));
            Long otherUserId = createUser(LocalDate.now().minusYears(20));

            Schedule schedule = createSchedule(false);
            holdSeats(schedule.getId(), ownerId, 1);

            ReservationRequest request =
                    new ReservationRequest(otherUserId, schedule.getId(), CardCompany.OTHER);

            // when
            // then
            assertThatThrownBy(() -> reservationService.reserve(request))
                    .isInstanceOf(InvalidRequestException.class);
        }
    }

    @Test
    @DisplayName("결제 실패 시 좌석은 해제된다.")
    void paymentFail_releasesSeats() {
        Long userId = createUser(LocalDate.now().minusYears(20));
        Schedule schedule = createSchedule(false);
        List<SeatAssignment> seats = holdSeats(schedule.getId(), userId, 1);

        paymentProcessor.willReturn(PaymentResult.failPay("카드 오류"));

        ReservationRequest request =
                new ReservationRequest(userId, schedule.getId(), CardCompany.OTHER);

        assertThatThrownBy(() -> reservationService.reserve(request))
                .isInstanceOf(InvalidRequestException.class);

        SeatAssignment sa = seatAssignmentRepository.findAll().get(0);
        assertThat(sa.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
    }
}
