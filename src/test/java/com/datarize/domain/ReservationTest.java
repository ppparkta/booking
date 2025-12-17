package com.datarize.domain;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

import com.datarize.exception.custom.InvalidRequestException;
import java.time.LocalDateTime;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class ReservationTest {

    Schedule futureSchedule() {
        Schedule schedule = Mockito.mock(Schedule.class);
        Mockito.when(schedule.getStartDateTime())
                .thenReturn(LocalDateTime.now().plusDays(1));
        return schedule;
    }

    Schedule pastSchedule() {
        Schedule schedule = Mockito.mock(Schedule.class);
        Mockito.when(schedule.getStartDateTime())
                .thenReturn(LocalDateTime.now().minusDays(1));
        return schedule;
    }

    @Nested
    @DisplayName("생성")
    class Constructor {

        @Test
        @DisplayName("예약 생성 시 상태는 RESERVED이고 userId와 schedule이 설정된다")
        void createReservation_success() {
            // given
            Long userId = 1L;
            Schedule schedule = futureSchedule();

            // when
            Reservation reservation = new Reservation(userId, schedule);

            // then
            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(reservation.getUserId()).isEqualTo(userId);
                softly.assertThat(reservation.getStatus())
                        .isEqualTo(ReservationStatus.RESERVED);
            });
        }
    }

    @Nested
    @DisplayName("취소")
    class Cancel {

        @Test
        @DisplayName("공연 시작 전이면 취소할 수 있다")
        void cancel_beforeShow_success() {
            // given
            Reservation reservation =
                    new Reservation(1L, futureSchedule());
            LocalDateTime now = LocalDateTime.now();

            // when
            reservation.cancel(now);

            // then
            assertThat(reservation.getStatus())
                    .isEqualTo(ReservationStatus.CANCELLED);
        }

        @Test
        @DisplayName("공연 시작 이후에는 취소할 수 없다")
        void cancel_afterShow_throws() {
            // given
            Reservation reservation =
                    new Reservation(1L, pastSchedule());

            // when
            // then
            assertThatThrownBy(() ->
                    reservation.cancel(LocalDateTime.now())
            ).isInstanceOf(InvalidRequestException.class)
                    .hasMessage("공연 시작 이후에는 취소할 수 없습니다.");
        }

        @Test
        @DisplayName("이미 취소된 예약을 다시 취소하면 예외가 발생한다")
        void cancel_twice_throws() {
            // given
            Reservation reservation =
                    new Reservation(1L, futureSchedule());

            reservation.cancel(LocalDateTime.now());

            // when & then
            assertThatThrownBy(() ->
                    reservation.cancel(LocalDateTime.now().plusSeconds(1))
            ).isInstanceOf(InvalidRequestException.class)
                    .hasMessage("이미 취소된 예약입니다.");
        }
    }
}
