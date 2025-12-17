package com.datarize.service;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

import com.datarize.domain.Schedule;
import com.datarize.domain.seat.Seat;
import com.datarize.domain.seat.SeatAssignment;
import com.datarize.domain.seat.SeatGrade;
import com.datarize.domain.seat.SeatPrice;
import com.datarize.domain.seat.SeatStatus;
import com.datarize.domain.seat.SeatType;
import com.datarize.domain.Show;
import com.datarize.dto.response.SeatDetailResponse;
import com.datarize.exception.custom.NotFoundException;
import com.datarize.repository.ScheduleRepository;
import com.datarize.repository.SeatAssignmentRepository;
import com.datarize.repository.SeatRepository;
import com.datarize.repository.ShowRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(SeatQueryService.class)
class SeatQueryServiceTest {

    @Autowired
    private ShowRepository showRepository;

    @Autowired
    private ScheduleRepository scheduleRepository;

    @Autowired
    private SeatRepository seatRepository;

    @Autowired
    private SeatAssignmentRepository seatAssignmentRepository;

    @Autowired
    private SeatQueryService seatQueryService;

    @Autowired
    private TestEntityManager em;

    @Test
    @DisplayName("존재하는 회차 ID로 좌석 + 상태 + 가격을 조회한다")
    void getSeats_success() {
        // given
        Show show = showRepository.save(
                new Show(
                        "레미제라블",
                        new SeatPrice(150000, 120000, 90000, 60000)
                )
        );
        Schedule schedule = scheduleRepository.save(
                new Schedule(
                        LocalDate.of(2026, 12, 25),
                        LocalTime.of(19, 0),
                        false,
                        show
                )
        );
        Seat seat = seatRepository.save(
                new Seat(1, 1, SeatGrade.VIP, SeatType.NORMAL)
        );
        seatAssignmentRepository.save(
                new SeatAssignment(
                        schedule,
                        seat,
                        SeatStatus.AVAILABLE
                )
        );

        em.flush();
        em.clear();

        // when
        List<SeatDetailResponse> result =
                seatQueryService.getSeats(schedule.getId());

        // then
        SoftAssertions.assertSoftly(softly -> {
            softly.assertThat(result).hasSize(1);

            SeatDetailResponse response = result.get(0);

            softly.assertThat(response.seatId()).isNotNull();
            softly.assertThat(response.grade()).isEqualTo("VIP");
            softly.assertThat(response.type()).isEqualTo("NORMAL");
            softly.assertThat(response.price()).isEqualTo(150000);
            softly.assertThat(response.status()).isEqualTo("AVAILABLE");
        });
    }

    @Test
    @DisplayName("19~20열 좌석은 COUPLE, 그 외는 NORMAL로 조회한다")
    void getSeats_coupleSeatRule() {
        // given
        Show show = showRepository.save(
                new Show(
                        "레미제라블",
                        new SeatPrice(150000, 120000, 90000, 60000)
                )
        );

        Schedule schedule = scheduleRepository.save(
                new Schedule(
                        LocalDate.of(2026, 12, 25),
                        LocalTime.of(19, 0),
                        false,
                        show
                )
        );

        // NORMAL 좌석 (1열)
        Seat normalSeat = seatRepository.save(
                new Seat(1, 1, SeatGrade.VIP, SeatType.NORMAL)
        );

        // COUPLE 좌석 (19열)
        Seat coupleSeat = seatRepository.save(
                new Seat(1, 19, SeatGrade.VIP, SeatType.COUPLE)
        );

        seatAssignmentRepository.save(
                new SeatAssignment(schedule, normalSeat, SeatStatus.AVAILABLE)
        );
        seatAssignmentRepository.save(
                new SeatAssignment(schedule, coupleSeat, SeatStatus.AVAILABLE)
        );

        em.flush();
        em.clear();

        // when
        List<SeatDetailResponse> result =
                seatQueryService.getSeats(schedule.getId());

        // then
        SoftAssertions.assertSoftly(softly -> {
            softly.assertThat(result).hasSize(2);

            SeatDetailResponse normal =
                    result.stream()
                            .filter(r -> r.column() == 1)
                            .findFirst()
                            .orElseThrow();

            SeatDetailResponse couple =
                    result.stream()
                            .filter(r -> r.column() == 19)
                            .findFirst()
                            .orElseThrow();

            softly.assertThat(normal.type()).isEqualTo("NORMAL");
            softly.assertThat(couple.type()).isEqualTo("COUPLE");
        });
    }

    @Test
    @DisplayName("존재하지 않는 회차 ID로 조회하면 NotFoundException예외가 발생한다.")
    void getSeats_scheduleNotFound() {
        // given
        Long invalidScheduleId = 999L;

        // when & then
        assertThatThrownBy(() -> seatQueryService.getSeats(invalidScheduleId))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("존재하지 않는 회차입니다.");
    }
}
