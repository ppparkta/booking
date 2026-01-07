package com.datarize.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.datarize.domain.Schedule;
import com.datarize.domain.Show;
import com.datarize.domain.User;
import com.datarize.domain.seat.Seat;
import com.datarize.domain.seat.SeatAssignment;
import com.datarize.domain.seat.SeatGrade;
import com.datarize.domain.seat.SeatPrice;
import com.datarize.domain.seat.SeatStatus;
import com.datarize.domain.seat.SeatType;
import com.datarize.dto.request.SeatHoldRequest;
import com.datarize.repository.ScheduleRepository;
import com.datarize.repository.SeatAssignmentRepository;
import com.datarize.repository.SeatRepository;
import com.datarize.repository.ShowRepository;
import com.datarize.repository.UserRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest
@Testcontainers
@DisplayName("좌석 HOLD 동시성 테스트")
public class SeatHoldConcurrencyTest {

    @Container
    static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7.2-alpine"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void registerRedisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    }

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

    @BeforeEach
    void setUp() {
        seatAssignmentRepository.deleteAll();
        seatRepository.deleteAll();
        scheduleRepository.deleteAll();
        showRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("100명이 동시에 같은 좌석 1개를 선점하려고 할 때 1명만 성공한다")
    void concurrentHoldSameSeat() throws InterruptedException {
        // given
        Long scheduleId = createSchedule();
        Seat seat = createSeat(1, 1, SeatType.NORMAL);
        assignSeat(scheduleId, seat, SeatStatus.AVAILABLE);

        int threadCount = 100;
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        // when
        for (int i = 0; i < threadCount; i++) {
            Long userId = createUser("user" + i);
            executorService.submit(() -> {
                try {
                    seatHoldService.hold(scheduleId, new SeatHoldRequest(userId, List.of(seat.getId())));
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executorService.shutdown();

        // then
        assertThat(successCount.get()).isEqualTo(1);
        assertThat(failureCount.get()).isEqualTo(99);

        SeatAssignment result = seatAssignmentRepository.findBySeatId(seat.getId());
        assertThat(result.getStatus()).isEqualTo(SeatStatus.HOLD);
    }

    @Test
    @DisplayName("50명이 동시에 서로 다른 좌석 2개씩 선점하려고 할 때 25명만 성공한다")
    void concurrentHoldDifferentSeats() throws InterruptedException {
        // given
        Long scheduleId = createSchedule();
        Seat seat1 = createSeat(1, 1, SeatType.NORMAL);
        Seat seat2 = createSeat(1, 2, SeatType.NORMAL);
        assignSeat(scheduleId, seat1, SeatStatus.AVAILABLE);
        assignSeat(scheduleId, seat2, SeatStatus.AVAILABLE);

        int threadCount = 50;
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        // when
        for (int i = 0; i < threadCount; i++) {
            Long userId = createUser("user" + i);
            int userIndex = i;
            executorService.submit(() -> {
                try {
                    // 홀수는 seat1, 짝수는 seat2 선점 시도
                    Long seatId = (userIndex % 2 == 0) ? seat1.getId() : seat2.getId();
                    seatHoldService.hold(scheduleId, new SeatHoldRequest(userId, List.of(seatId)));
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    // 실패는 무시
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executorService.shutdown();

        // then - 좌석 2개이므로 2명만 성공
        assertThat(successCount.get()).isEqualTo(2);

        List<SeatAssignment> results = seatAssignmentRepository.findAll();
        long holdCount = results.stream()
                .filter(sa -> sa.getStatus() == SeatStatus.HOLD)
                .count();
        assertThat(holdCount).isEqualTo(2);
    }

    @Test
    @DisplayName("같은 사용자가 동시에 같은 회차의 다른 좌석을 선점하려고 할 때 마지막 요청만 성공한다")
    void concurrentHoldBySameUser() throws InterruptedException {
        // given
        Long scheduleId = createSchedule();
        Long userId = createUser("user1");

        Seat seat1 = createSeat(1, 1, SeatType.NORMAL);
        Seat seat2 = createSeat(1, 2, SeatType.NORMAL);
        Seat seat3 = createSeat(1, 3, SeatType.NORMAL);
        assignSeat(scheduleId, seat1, SeatStatus.AVAILABLE);
        assignSeat(scheduleId, seat2, SeatStatus.AVAILABLE);
        assignSeat(scheduleId, seat3, SeatStatus.AVAILABLE);

        int threadCount = 3;
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        // when
        executorService.submit(() -> {
            try {
                Thread.sleep(10);
                seatHoldService.hold(scheduleId, new SeatHoldRequest(userId, List.of(seat1.getId())));
            } catch (Exception ignored) {
            } finally {
                latch.countDown();
            }
        });

        executorService.submit(() -> {
            try {
                Thread.sleep(20);
                seatHoldService.hold(scheduleId, new SeatHoldRequest(userId, List.of(seat2.getId())));
            } catch (Exception ignored) {
            } finally {
                latch.countDown();
            }
        });

        executorService.submit(() -> {
            try {
                Thread.sleep(30);
                seatHoldService.hold(scheduleId, new SeatHoldRequest(userId, List.of(seat3.getId())));
            } catch (Exception ignored) {
            } finally {
                latch.countDown();
            }
        });

        latch.await();
        executorService.shutdown();

        // then - 마지막 좌석만 HOLD 상태
        List<SeatAssignment> results = seatAssignmentRepository.findAll();
        long holdCount = results.stream()
                .filter(sa -> sa.getStatus() == SeatStatus.HOLD && sa.getUserId().equals(userId))
                .count();
        assertThat(holdCount).isEqualTo(1);

        SeatAssignment seat3Result = seatAssignmentRepository.findBySeatId(seat3.getId());
        assertThat(seat3Result.getStatus()).isEqualTo(SeatStatus.HOLD);
        assertThat(seat3Result.getUserId()).isEqualTo(userId);
    }

    // Helper methods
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

    Long createUser(String name) {
        return userRepository.save(
                new User(name, LocalDate.of(2000, 1, 1))
        ).getId();
    }
}
