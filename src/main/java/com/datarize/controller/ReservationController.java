package com.datarize.controller;

import com.datarize.dto.request.ReservationCancelRequest;
import com.datarize.dto.request.ReservationRequest;
import com.datarize.dto.response.ReservationResponse;
import com.datarize.exception.custom.ErrorResponse;
import com.datarize.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Reservation API", description = "공연 예약 및 예약 정보 조회")
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @Operation(
            summary = "좌석 예약 확정", description = "사용자가 임시 배정(HOLD)한 좌석을 결제 후 예약 확정합니다.",
            responses = {
                    @ApiResponse(responseCode = "201", description = "예약 성공",
                            content = @Content(schema = @Schema(implementation = ReservationResponse.class))),
                    @ApiResponse(responseCode = "400", description = "잘못된 요청 (HOLD 없음, 부분 예약, 만료, 결제 실패 등)",
                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "404", description = "사용자 또는 회차 없음",
                            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
            }
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse reserve(@RequestBody ReservationRequest request) {
        return reservationService.reserve(request);
    }

    @Operation(
            summary = "예약 취소", description = "이미 확정된 예약을 취소합니다.",
            responses = {
                    @ApiResponse(responseCode = "204", description = "예약 취소 성공"),
                    @ApiResponse(responseCode = "400", description = "취소 불가 상태 (공연 시작 후, 이미 취소된 예약 등)",
                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "403", description = "예약자 본인이 아님",
                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "404", description = "예약 정보 없음",
                            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
            }
    )
    @ApiResponse
    @DeleteMapping("/{reservationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(
            @Parameter(description = "취소 예약 ID", example = "1", required = true)
            @PathVariable("reservationId") Long reservationId,
            @RequestBody ReservationCancelRequest request
    ) {
        reservationService.cancel(reservationId, request);
    }
}
