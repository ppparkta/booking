package com.datarize.controller;

import static org.hamcrest.Matchers.equalTo;

import com.datarize.domain.Reservation;
import com.datarize.domain.Schedule;
import com.datarize.domain.Show;
import com.datarize.domain.User;
import com.datarize.domain.seat.Seat;
import com.datarize.domain.seat.SeatAssignment;
import com.datarize.domain.seat.SeatGrade;
import com.datarize.domain.seat.SeatPrice;
import com.datarize.domain.seat.SeatStatus;
import com.datarize.domain.seat.SeatType;
import com.datarize.repository.ReservationRepository;
import com.datarize.repository.ScheduleRepository;
import com.datarize.repository.SeatAssignmentRepository;
import com.datarize.repository.SeatRepository;
import com.datarize.repository.ShowRepository;
import com.datarize.repository.UserRepository;
import io.restassured.RestAssured;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class UserControllerIntegrationTest {

    @LocalServerPort
    int port;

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

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    @Test
    void 사용자_예약_목록_조회_성공() {
        Long userId = userRepository.save(
                new User("user", LocalDate.now().minusYears(20))
        ).getId();

        Show show = showRepository.save(
                new Show("공연", new SeatPrice(1000, 1000, 1000, 1000))
        );

        Schedule schedule = scheduleRepository.save(
                new Schedule(LocalDate.now().plusDays(1), LocalTime.of(19, 0), false, show)
        );

        Reservation reservation =
                reservationRepository.save(new Reservation(userId, schedule));

        Seat seat = seatRepository.save(
                new Seat(1, 1, SeatGrade.VIP, SeatType.NORMAL)
        );

        SeatAssignment sa = new SeatAssignment(schedule, seat, SeatStatus.AVAILABLE);
        sa.hold(userId, 1, LocalDateTime.now());
        sa.reserve(reservation);
        seatAssignmentRepository.saveAndFlush(sa);

        RestAssured
                .given()
                .when()
                .get("/api/users/{userId}/reservations", userId)
                .then()
                .statusCode(200)
                .body("size()", equalTo(1))
                .body("[0].showTitle", equalTo("공연"))
                .body("[0].seats.size()", equalTo(1))
                .body("[0].seats[0].row", equalTo(1))
                .body("[0].seats[0].col", equalTo(1));
    }
}
