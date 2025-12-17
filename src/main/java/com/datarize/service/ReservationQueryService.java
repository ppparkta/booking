package com.datarize.service;


import com.datarize.dto.response.SeatSimpleResponse;
import com.datarize.dto.response.UserReservationResponse;
import com.datarize.repository.ReservationRepository;
import com.datarize.repository.SeatAssignmentRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReservationQueryService {

    private final ReservationRepository reservationRepository;
    private final SeatAssignmentRepository seatAssignmentRepository;

    public ReservationQueryService(
            ReservationRepository reservationRepository,
            SeatAssignmentRepository seatAssignmentRepository
    ) {
        this.reservationRepository = reservationRepository;
        this.seatAssignmentRepository = seatAssignmentRepository;
    }

    public List<UserReservationResponse> findUserReservations(Long userId) {
        return reservationRepository.findAllByUserId(userId)
                .stream()
                .map(reservation -> new UserReservationResponse(
                        reservation.getId(),
                        reservation.getSchedule().getShow().getTitle(),
                        reservation.getSchedule().getStartDateTime(),
                        reservation.getStatus(),
                        seatAssignmentRepository
                                .findAllByReservationId(reservation.getId())
                                .stream()
                                .map(sa -> new SeatSimpleResponse(
                                        sa.getSeat().getRowNo(),
                                        sa.getSeat().getColNo(),
                                        sa.getSeat().getGrade(),
                                        sa.getSeat().getType()
                                ))
                                .toList()
                ))
                .toList();
    }
}
