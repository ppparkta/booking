package com.datarize.domain;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
        @DisplayName("AVAILABLE로 생성하면 userId는 null, holdExpiredAt은 2099-12-31 23:59:59로 설정된다")
        void constructor_available_setsDefaults() {
            // given
            LocalDateTime expected = LocalDateTime.of(2099, 12, 31, 23, 59, 59);

            // when
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE);

            // then
            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
                softly.assertThat(sa.getUserId()).isNull();
                softly.assertThat(sa.getHoldExpiredAt()).isEqualTo(expected);
            });
        }

        @Test
        @DisplayName("HOLD로 생성하면 userId는 null, holdExpiredAt은 미래 시간으로 설정된다")
        void constructor_hold_setsFutureExpiry() {
            // given
            LocalDateTime before = LocalDateTime.now();

            // when
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.HOLD);

            // then
            LocalDateTime after = LocalDateTime.now();
            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.HOLD);
                softly.assertThat(sa.getUserId()).isNull();
                softly.assertThat(sa.getHoldExpiredAt()).isAfter(before);
                softly.assertThat(sa.getHoldExpiredAt()).isBeforeOrEqualTo(after.plusMinutes(5).plusSeconds(1));
            });
        }
    }

    @Nested
    @DisplayName("hold()")
    class HoldMethod {

        @Test
        @DisplayName("AVAILABLE 상태면 HOLD로 전이되고 userId/holdExpiredAt이 설정된다")
        void hold_fromAvailable_success() {
            // given
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE);
            Long userId = 10L;
            LocalDateTime now = LocalDateTime.of(2026, 1, 1, 12, 0, 0);

            // when
            sa.hold(userId, now);

            // then
            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.HOLD);
                softly.assertThat(sa.getUserId()).isEqualTo(userId);
                softly.assertThat(sa.getHoldExpiredAt()).isEqualTo(now.plusMinutes(5));
            });
        }

        @Test
        @DisplayName("AVAILABLE이 아니면 예외를 던진다")
        void hold_notAvailable_throws() {
            // given
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.HOLD);

            // when & then
            assertThatThrownBy(() -> sa.hold(1L, LocalDateTime.now()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("이미 선택된 좌석");
        }
    }

    @Nested
    @DisplayName("releaseIfExpired()")
    class ReleaseIfExpiredMethod {

        @Test
        @DisplayName("HOLD 상태이고 만료 시간이 지났으면 AVAILABLE로 전이되고 userId/holdExpiredAt은 null이 된다")
        void releaseIfExpired_expired_hold_releases() {
            // given
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE);
            sa.hold(7L, LocalDateTime.of(2026, 1, 1, 12, 0, 0));
            LocalDateTime afterExpiry = LocalDateTime.of(2026, 1, 1, 12, 6, 0);

            // when
            sa.releaseIfExpired(afterExpiry);

            // then
            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
                softly.assertThat(sa.getUserId()).isNull();
                softly.assertThat(sa.getHoldExpiredAt()).isNull();
            });
        }

        @Test
        @DisplayName("HOLD 상태이지만 아직 만료 전이면 상태는 유지된다")
        void releaseIfExpired_notExpired_noChange() {
            // given
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE);
            LocalDateTime now = LocalDateTime.of(2026, 1, 1, 12, 0, 0);
            sa.hold(7L, now);
            LocalDateTime beforeExpiry = now.plusMinutes(4).plusSeconds(59);

            // when
            sa.releaseIfExpired(beforeExpiry);

            // then
            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.HOLD);
                softly.assertThat(sa.getUserId()).isEqualTo(7L);
                softly.assertThat(sa.getHoldExpiredAt()).isEqualTo(now.plusMinutes(5));
            });
        }

        @Test
        @DisplayName("HOLD가 아니면 만료 시간이 지나도 아무 변화가 없다")
        void releaseIfExpired_notHold_noChange() {
            // given
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE);
            LocalDateTime later = LocalDateTime.of(2030, 1, 1, 0, 0, 0);
            LocalDateTime expected = LocalDateTime.of(2099, 12, 31, 23, 59, 59);

            // when
            sa.releaseIfExpired(later);

            // then
            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
                softly.assertThat(sa.getUserId()).isNull();
                softly.assertThat(sa.getHoldExpiredAt()).isEqualTo(expected);
            });
        }
    }

    @Nested
    @DisplayName("releaseImmediately()")
    class ReleaseImmediatelyMethod {

        @Test
        @DisplayName("즉시 해제하면 AVAILABLE로 전이되고 userId는 null, holdExpiredAt은 2099-12-31로 설정된다")
        void releaseImmediately_setsAvailableAndDefaultExpiry() {
            // given
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE);
            sa.hold(7L, LocalDateTime.of(2026, 1, 1, 12, 0, 0));
            LocalDateTime expected = LocalDateTime.of(2099, 12, 31, 23, 59, 59);

            // when
            sa.releaseImmediately();

            // then
            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
                softly.assertThat(sa.getUserId()).isNull();
                softly.assertThat(sa.getHoldExpiredAt()).isEqualTo(expected);
            });
        }

        @Test
        @DisplayName("이미 AVAILABLE이어도 호출하면 동일한 상태로 유지된다")
        void releaseImmediately_idempotentOnAvailable() {
            // given
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE);
            LocalDateTime expected = LocalDateTime.of(2099, 12, 31, 23, 59, 59);

            // when
            sa.releaseImmediately();

            // then
            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
                softly.assertThat(sa.getUserId()).isNull();
                softly.assertThat(sa.getHoldExpiredAt()).isEqualTo(expected);
            });
        }
    }

    @Nested
    @DisplayName("연쇄 시나리오")
    class ChainScenarios {

        @Test
        @DisplayName("AVAILABLE -> HOLD -> releaseImmediately -> HOLD 재호출이 가능하다")
        void hold_release_hold_again() {
            // given
            SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE);
            Long userId = 1L;
            LocalDateTime now = LocalDateTime.of(2026, 1, 1, 12, 0, 0);

            // when
            sa.hold(userId, now);
            sa.releaseImmediately();
            sa.hold(userId, now.plusMinutes(10));

            // then
            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.HOLD);
                softly.assertThat(sa.getUserId()).isEqualTo(userId);
                softly.assertThat(sa.getHoldExpiredAt()).isEqualTo(now.plusMinutes(10).plusMinutes(5));
            });
        }
    }
}
