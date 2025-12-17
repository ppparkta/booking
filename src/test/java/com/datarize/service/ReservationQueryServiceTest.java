package com.datarize.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.datarize.domain.Reservation;
import com.datarize.domain.Schedule;
import com.datarize.domain.seat.Seat;
import com.datarize.domain.seat.SeatAssignment;
import com.datarize.domain.Show;
import com.datarize.domain.User;
import com.datarize.domain.seat.SeatGrade;
import com.datarize.domain.seat.SeatPrice;
import com.datarize.domain.seat.SeatStatus;
import com.datarize.domain.seat.SeatType;
import com.datarize.dto.response.UserReservationResponse;
import com.datarize.exception.custom.NotFoundException;
import com.datarize.repository.ReservationRepository;
import com.datarize.repository.ScheduleRepository;
import com.datarize.repository.SeatAssignmentRepository;
import com.datarize.repository.SeatRepository;
import com.datarize.repository.ShowRepository;
import com.datarize.repository.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(ReservationQueryService.class)
class ReservationQueryServiceTest {

    @Autowired
    ReservationQueryService reservationQueryService;
    @Autowired
    UserRepository userRepository;
    @Autowired
    ReservationRepository reservationRepository;
    @Autowired
    SeatAssignmentRepository seatAssignmentRepository;
    @Autowired
    SeatRepository seatRepository;
    @Autowired
    ScheduleRepository scheduleRepository;
    @Autowired
    ShowRepository showRepository;

    @Nested
    @DisplayName("예약 조회")
    class FindUserReservations {

        @Test
        @DisplayName("존재하지 않는 사용자면 예외가 발생한다")
        void userNotFound_throws() {
            // given
            Long invalidUserId = 999L;

            // when & then
            assertThatThrownBy(() ->
                    reservationQueryService.findUserReservations(invalidUserId)
            ).isInstanceOf(NotFoundException.class);
        }

        @Test
        @DisplayName("사용자는 존재하지만 예약이 없으면 빈 목록을 반환한다")
        void noReservation_returnsEmptyList() {
            // given
            Long userId = userRepository.save(
                    new User("user", LocalDate.now().minusYears(20))
            ).getId();

            // when
            List<UserReservationResponse> result =
                    reservationQueryService.findUserReservations(userId);

            // then
            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("사용자의 예약과 좌석 정보가 정상적으로 조회된다")
        void reservationWithSeats_success() {
            // given
            Long userId = userRepository.save(
                    new User("user", LocalDate.now().minusYears(20))
            ).getId();

            Show show = showRepository.save(
                    new Show("공연", new SeatPrice(1000, 1000, 1000, 1000))
            );

            Schedule schedule = scheduleRepository.save(
                    new Schedule(
                            LocalDate.now().plusDays(1),
                            LocalTime.of(19, 0),
                            false,
                            show
                    )
            );

            Reservation reservation =
                    reservationRepository.save(new Reservation(userId, schedule));

            Seat seat = seatRepository.save(
                    new Seat(1, 1, SeatGrade.VIP, SeatType.NORMAL)
            );

            SeatAssignment sa =
                    seatAssignmentRepository.save(
                            new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE)
                    );

            sa.hold(userId, 1, LocalDateTime.now());
            sa.reserve(reservation);

            // when
            List<UserReservationResponse> result =
                    reservationQueryService.findUserReservations(userId);

            // then
            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(result).hasSize(1);
                UserReservationResponse response = result.get(0);
                softly.assertThat(response.showTitle()).isEqualTo("공연");
                softly.assertThat(response.seats()).hasSize(1);
                softly.assertThat(response.seats().get(0).row()).isEqualTo(1);
                softly.assertThat(response.seats().get(0).col()).isEqualTo(1);
                softly.assertThat(response.seats().get(0).grade()).isEqualTo(SeatGrade.VIP);
                softly.assertThat(response.seats().get(0).type()).isEqualTo(SeatType.NORMAL);
            });
        }
    }
}
