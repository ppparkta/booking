package com.datarize.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.datarize.domain.Schedule;
import com.datarize.domain.seat.Seat;
import com.datarize.domain.seat.SeatAssignment;
import com.datarize.domain.Show;
import com.datarize.domain.User;
import com.datarize.domain.seat.SeatGrade;
import com.datarize.domain.seat.SeatPrice;
import com.datarize.domain.seat.SeatStatus;
import com.datarize.domain.seat.SeatType;
import com.datarize.dto.request.SeatHoldRequest;
import com.datarize.exception.custom.InvalidRequestException;
import com.datarize.repository.ScheduleRepository;
import com.datarize.repository.SeatAssignmentRepository;
import com.datarize.repository.SeatRepository;
import com.datarize.repository.ShowRepository;
import com.datarize.repository.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.IntStream;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(SeatHoldService.class)
public class SeatHoldServiceTest {

    @Autowired
    SeatHoldService seatHoldService;

    @Autowired
    SeatRepository seatRepository;

    @Autowired
    SeatAssignmentRepository seatAssignmentRepository;

    @Autowired
    ScheduleRepository scheduleRepository;

    @Autowired
    ShowRepository showRepository;

    @Autowired
    UserRepository userRepository;

    Long createSchedule() {
        Show show = showRepository.save(
                new Show("레미제라블", new SeatPrice(100, 80, 60, 40))
        );
        return scheduleRepository.save(
                new Schedule(
                        LocalDate.of(2026, 12, 25),
                        LocalTime.of(19, 0),
                        false,
                        show
                )
        ).getId();
    }

    Seat createSeat(int row, int col, SeatType type) {
        return seatRepository.save(
                new Seat(row, col, SeatGrade.VIP, type)
        );
    }

    void assignSeat(Long scheduleId, Seat seat, SeatStatus status) {
        Schedule schedule = scheduleRepository.findById(scheduleId).orElseThrow();
        seatAssignmentRepository.save(
                new SeatAssignment(schedule, seat, status)
        );
    }

    Long createUser() {
        return userRepository.save(
                new User("user", LocalDate.of(2000, 1, 1))
        ).getId();
    }

    @Nested
    @DisplayName("좌석 임시 배정 성공")
    class HoldSuccess {

        @Test
        @DisplayName("예약 가능한 좌석을 정상적으로 HOLD 한다")
        void hold_success() {
            // given
            Long scheduleId = createSchedule();
            Long userId = createUser();
            Seat seat = createSeat(1, 1, SeatType.NORMAL);
            assignSeat(scheduleId, seat, SeatStatus.AVAILABLE);

            // when
            seatHoldService.hold(scheduleId, new SeatHoldRequest(userId, List.of(seat.getId()))
            );

            // then
            List<SeatAssignment> result = seatAssignmentRepository.findAll();
            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(result).hasSize(1);
                SeatAssignment sa = result.get(0);
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.HOLD);
                softly.assertThat(sa.getUserId()).isEqualTo(userId);
                softly.assertThat(sa.getHoldExpiredAt()).isAfter(LocalDateTime.now());
            });
        }
    }

    @Nested
    @DisplayName("좌석 개수 제한")
    class SeatCountValidation {

        @Test
        @DisplayName("5개 초과 선택 시 실패")
        void exceedSeatLimit() {
            // given
            Long scheduleId = createSchedule();
            Long userId = createUser();

            List<Long> seatIds = IntStream.rangeClosed(1, 6)
                    .mapToObj(i -> createSeat(1, i, SeatType.NORMAL).getId())
                    .toList();

            // when
            // then
            assertThatThrownBy(() ->
                    seatHoldService.hold(scheduleId, new SeatHoldRequest(userId, seatIds)))
                    .isInstanceOf(InvalidRequestException.class);
        }
    }

    @Nested
    @DisplayName("커플석 규칙")
    class CoupleSeatRule {

        @Test
        @DisplayName("커플석 1석만 선택하면 실패")
        void singleCoupleSeatRejected() {
            // given
            Long scheduleId = createSchedule();
            Long userId = createUser();
            Seat couple = createSeat(3, 19, SeatType.COUPLE);
            assignSeat(scheduleId, couple, SeatStatus.AVAILABLE);

            // when
            // then
            assertThatThrownBy(() ->
                    seatHoldService.hold(scheduleId,
                            new SeatHoldRequest(userId, List.of(couple.getId()))))
                    .isInstanceOf(InvalidRequestException.class);
        }

        @Test
        @DisplayName("커플석 19·20열을 함께 선택하면 성공")
        void validCoupleSeat() {
            // given
            Long scheduleId = createSchedule();
            Long userId = createUser();

            Seat left = createSeat(3, 19, SeatType.COUPLE);
            Seat right = createSeat(3, 20, SeatType.COUPLE);
            assignSeat(scheduleId, left, SeatStatus.AVAILABLE);
            assignSeat(scheduleId, right, SeatStatus.AVAILABLE);

            // when
            seatHoldService.hold(scheduleId, new SeatHoldRequest(userId, List.of(left.getId(), right.getId())));

            // then
            List<SeatAssignment> result = seatAssignmentRepository.findAll();
            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(result).hasSize(2);
                softly.assertThat(result).allMatch(sa -> sa.getStatus() == SeatStatus.HOLD);
                softly.assertThat(result).allMatch(sa -> sa.getUserId().equals(userId));
            });
        }
    }

    @Nested
    @DisplayName("임시 배정 만료")
    class HoldExpiration {

        @Test
        @DisplayName("5분이 지나면 HOLD는 자동 해제된다")
        void holdExpiresAfterFiveMinutes() {
            // given
            Schedule schedule = Mockito.mock(Schedule.class);
            Seat seat = Mockito.mock(Seat.class);

            SeatAssignment sa =
                    new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE);
            sa.hold(1L, 1, LocalDateTime.now());

            // when
            sa.releaseIfExpired(LocalDateTime.now().plusMinutes(6));

            // then
            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(sa.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
                softly.assertThat(sa.getUserId()).isNull();
            });
        }
    }

    @Nested
    @DisplayName("사용자별 HOLD 정책")
    class UserHoldPolicy {

        @Test
        @DisplayName("같은 회차의 기존 HOLD는 새 요청 시 자동 해제된다")
        void replacePreviousHold() {
            // given
            Long scheduleId = createSchedule();
            Long userId = createUser();

            Seat seat1 = createSeat(1, 1, SeatType.NORMAL);
            Seat seat2 = createSeat(1, 2, SeatType.NORMAL);
            assignSeat(scheduleId, seat1, SeatStatus.AVAILABLE);
            assignSeat(scheduleId, seat2, SeatStatus.AVAILABLE);

            // when
            seatHoldService.hold(
                    scheduleId,
                    new SeatHoldRequest(userId, List.of(seat1.getId()))
            );
            seatHoldService.hold(
                    scheduleId,
                    new SeatHoldRequest(userId, List.of(seat2.getId()))
            );

            // then
            SeatAssignment oldSeat = seatAssignmentRepository.findBySeatId(seat1.getId());
            SeatAssignment newSeat = seatAssignmentRepository.findBySeatId(seat2.getId());

            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(oldSeat.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
                softly.assertThat(newSeat.getStatus()).isEqualTo(SeatStatus.HOLD);
                softly.assertThat(newSeat.getUserId()).isEqualTo(userId);
            });
        }

        @Test
        @DisplayName("사용자는 서로 다른 회차에서 동시에 HOLD 가능하다")
        void multipleSchedulesAllowed() {
            // given
            Long schedule1 = createSchedule();
            Long schedule2 = createSchedule();
            Long userId = createUser();

            Seat seat1 = createSeat(1, 1, SeatType.NORMAL);
            Seat seat2 = createSeat(1, 2, SeatType.NORMAL);
            assignSeat(schedule1, seat1, SeatStatus.AVAILABLE);
            assignSeat(schedule2, seat2, SeatStatus.AVAILABLE);

            // when
            seatHoldService.hold(schedule1, new SeatHoldRequest(userId, List.of(seat1.getId())));
            seatHoldService.hold(schedule2, new SeatHoldRequest(userId, List.of(seat2.getId())));

            // then
            List<SeatAssignment> result = seatAssignmentRepository.findAll();
            SoftAssertions.assertSoftly(softly -> {
                softly.assertThat(result).hasSize(2);
                softly.assertThat(result).allMatch(sa -> sa.getStatus() == SeatStatus.HOLD);
                softly.assertThat(result).allMatch(sa -> sa.getUserId().equals(userId));
            });
        }
    }
}
