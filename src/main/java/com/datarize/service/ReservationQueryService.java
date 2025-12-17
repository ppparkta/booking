package com.datarize.service;


import com.datarize.domain.Reservation;
import com.datarize.domain.seat.SeatAssignment;
import com.datarize.dto.response.SeatSimpleResponse;
import com.datarize.dto.response.UserReservationResponse;
import com.datarize.exception.custom.NotFoundException;
import com.datarize.repository.ReservationRepository;
import com.datarize.repository.SeatAssignmentRepository;
import com.datarize.repository.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReservationQueryService {

    private final UserRepository userRepository;
    private final ReservationRepository reservationRepository;
    private final SeatAssignmentRepository seatAssignmentRepository;

    public ReservationQueryService(
            UserRepository userRepository,
            ReservationRepository reservationRepository,
            SeatAssignmentRepository seatAssignmentRepository
    ) {
        this.userRepository = userRepository;
        this.reservationRepository = reservationRepository;
        this.seatAssignmentRepository = seatAssignmentRepository;
    }

    public List<UserReservationResponse> findUserReservations(Long userId) {
        validateUserExists(userId);

        return reservationRepository.findAllByUserId(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private void validateUserExists(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("존재하지 않는 사용자입니다.");
        }
    }

    private UserReservationResponse toResponse(Reservation reservation) {
        return new UserReservationResponse(
                reservation.getId(),
                reservation.getSchedule().getShow().getTitle(),
                reservation.getSchedule().getStartDateTime(),
                findSeats(reservation.getId())
        );
    }

    private List<SeatSimpleResponse> findSeats(Long reservationId) {
        return seatAssignmentRepository.findAllByReservationId(reservationId)
                .stream()
                .map(this::toSeat)
                .toList();
    }

    private SeatSimpleResponse toSeat(SeatAssignment sa) {
        return new SeatSimpleResponse(
                sa.getSeat().getRowNo(),
                sa.getSeat().getColNo(),
                sa.getSeat().getGrade(),
                sa.getSeat().getType()
        );
    }
}
