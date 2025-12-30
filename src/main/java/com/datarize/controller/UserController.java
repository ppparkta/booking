package com.datarize.controller;

import com.datarize.dto.request.UserRegisterRequest;
import com.datarize.dto.response.SeatDetailResponse;
import com.datarize.dto.response.UserReservationResponse;
import com.datarize.service.ReservationQueryService;
import com.datarize.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "User API", description = "회원가입 및 회원 정보 조회")
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final ReservationQueryService reservationQueryService;

    public UserController(UserService userService, ReservationQueryService reservationQueryService) {
        this.userService = userService;
        this.reservationQueryService = reservationQueryService;
    }

    @Operation(
            summary = "회차별 좌석 조회", description = "특정 공연 회차의 좌석 정보와 상태를 조회합니다.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "좌석 조회 성공", content = @Content(schema = @Schema(implementation = SeatDetailResponse.class))),
                    @ApiResponse(responseCode = "404", description = "존재하지 않는 회차")
            }
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Long register(
            @Valid @RequestBody UserRegisterRequest request
    ) {
        return userService.register(request);
    }

    @Operation(
            summary = "사용자 예약 목록 조회", description = "특정 사용자의 예약 목록과 예약된 좌석 정보를 조회합니다.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "예약 목록 조회 성공",
                            content = @Content(schema = @Schema(implementation = UserReservationResponse.class))),
                    @ApiResponse(responseCode = "404", description = "존재하지 않는 사용자")
            }
    )
    @GetMapping("/{userId}/reservations")
    public List<UserReservationResponse> getUserReservations(
            @Parameter(description = "사용자 ID", example = "1", required = true)
            @PathVariable Long userId
    ) {
        return reservationQueryService.findUserReservations(userId);
    }
}
