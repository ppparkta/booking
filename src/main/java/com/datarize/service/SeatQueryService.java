package com.datarize.service;

import com.datarize.domain.seat.Seat;
import com.datarize.domain.seat.SeatAssignment;
import com.datarize.domain.Show;
import com.datarize.dto.response.SeatDetailResponse;
import com.datarize.exception.custom.NotFoundException;
import com.datarize.repository.ScheduleRepository;
import com.datarize.repository.SeatAssignmentRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SeatQueryService {

    private final SeatAssignmentRepository seatAssignmentRepository;
    private final ScheduleRepository scheduleRepository;

    public SeatQueryService(
            SeatAssignmentRepository seatAssignmentRepository,
            ScheduleRepository scheduleRepository
    ) {
        this.seatAssignmentRepository = seatAssignmentRepository;
        this.scheduleRepository = scheduleRepository;
    }

    public List<SeatDetailResponse> getSeats(Long scheduleId) {
        validateSchedule(scheduleId);

        return seatAssignmentRepository.findAllByScheduleId(scheduleId).stream()
                .map(this::toSeatDetail)
                .toList();
    }

    private void validateSchedule(Long scheduleId) {
        if (!scheduleRepository.existsById(scheduleId)) {
            throw new NotFoundException("존재하지 않는 회차입니다.");
        }
    }

    private SeatDetailResponse toSeatDetail(SeatAssignment seatAssignment) {
        Seat seat = seatAssignment.getSeat();
        Show show = seatAssignment.getSchedule().getShow();

        return new SeatDetailResponse(
                seat.getId(),
                seat.getRowNo(),
                seat.getColNo(),
                seat.getGrade().name(),
                seat.getType().name(),
                show.getSeatPrice().getPrice(seat.getGrade()),
                seatAssignment.getStatus().name()
        );
    }
}
