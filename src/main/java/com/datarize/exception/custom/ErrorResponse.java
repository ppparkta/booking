package com.datarize.exception.custom;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "에러 응답 공통 타입")
public class ErrorResponse {

    @Schema(example = "ScheduleNotFound")
    private final String code;

    @Schema(example = "존재하지 않는 회차입니다.")
    private final String message;

    public ErrorResponse(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
