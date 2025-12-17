package com.datarize.domain;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.datarize.domain.seat.Seat;
import com.datarize.domain.seat.SeatAssignment;
import com.datarize.domain.seat.SeatStatus;
import java.time.LocalDateTime;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SeatAssignmentTest {

    private final Seat seat = Mockito.mock(Seat.class);
    private final Schedule schedule = Mockito.mock(Schedule.class);

    @Nested
    @DisplayName("생성자")
    class ConstructorBehavior {

        @Test
        @DisplayName("AVAILABLE로 생성하면 userId와 holdExpiredAt은 null이다")
        void constructor_available_setsDefaults() {
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE);

            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
                softly.assertThat(sa.getUserId()).isNull();
                softly.assertThat(sa.getHoldExpiredAt()).isNull();
            });
        }

        @Test
        @DisplayName("HOLD로 생성해도 holdExpiredAt은 null이다 (hold()에서 설정)")
        void constructor_hold_hasNoExpiryUntilHoldCalled() {
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.HOLD);

            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.HOLD);
                softly.assertThat(sa.getUserId()).isNull();
                softly.assertThat(sa.getHoldExpiredAt()).isNull();
            });
        }
    }

    @Nested
    @DisplayName("hold()")
    class HoldMethod {

        @Test
        @DisplayName("AVAILABLE 상태면 HOLD로 전이되고 만료 시간이 설정된다")
        void hold_fromAvailable_success() {
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE);
            LocalDateTime now = LocalDateTime.of(2026, 1, 1, 12, 0, 0);

            sa.hold(10L, 1, now);

            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.HOLD);
                softly.assertThat(sa.getUserId()).isEqualTo(10L);
                softly.assertThat(sa.getHoldExpiredAt()).isEqualTo(now.plusMinutes(5));
            });
        }

        @Test
        @DisplayName("AVAILABLE이 아니면 예외를 던진다")
        void hold_notAvailable_throws() {
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.HOLD);

            assertThatThrownBy(() -> sa.hold(1L, 1, LocalDateTime.now()))
                    .isInstanceOf(IllegalStateException.class);
        }
    }

    @Nested
    @DisplayName("releaseIfExpired()")
    class ReleaseIfExpiredMethod {

        @Test
        @DisplayName("만료되면 AVAILABLE로 전이되고 holdExpiredAt은 null이 된다")
        void releaseIfExpired_expired_hold_releases() {
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE);
            sa.hold(7L, 1, LocalDateTime.of(2026, 1, 1, 12, 0, 0));

            sa.releaseIfExpired(LocalDateTime.of(2026, 1, 1, 12, 6, 0));

            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
                softly.assertThat(sa.getUserId()).isNull();
                softly.assertThat(sa.getHoldExpiredAt()).isNull();
            });
        }

        @Test
        @DisplayName("아직 만료 전이면 상태가 유지된다")
        void releaseIfExpired_notExpired_noChange() {
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE);
            LocalDateTime now = LocalDateTime.of(2026, 1, 1, 12, 0, 0);
            sa.hold(7L, 1, now);

            sa.releaseIfExpired(now.plusMinutes(4));

            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.HOLD);
                softly.assertThat(sa.getHoldExpiredAt()).isEqualTo(now.plusMinutes(5));
            });
        }
    }

    @Nested
    @DisplayName("releaseImmediately()")
    class ReleaseImmediatelyMethod {

        @Test
        @DisplayName("즉시 AVAILABLE로 전이된다")
        void releaseImmediately_setsAvailable() {
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE);
            sa.hold(7L, 1, LocalDateTime.of(2026, 1, 1, 12, 0, 0));

            sa.releaseImmediately();

            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
                softly.assertThat(sa.getHoldExpiredAt()).isNull();
            });
        }
    }

    @Nested
    @DisplayName("연쇄 시나리오")
    class ChainScenarios {

        @Test
        @DisplayName("AVAILABLE → HOLD → releaseImmediately → HOLD 재호출 가능")
        void hold_release_hold_again() {
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE);
            LocalDateTime now = LocalDateTime.of(2026, 1, 1, 12, 0, 0);

            sa.hold(1L, 1, now);
            sa.releaseImmediately();
            sa.hold(1L, 1, now.plusMinutes(10));

            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.HOLD);
                softly.assertThat(sa.getHoldExpiredAt())
                        .isEqualTo(now.plusMinutes(15));
            });
        }
    }
}
