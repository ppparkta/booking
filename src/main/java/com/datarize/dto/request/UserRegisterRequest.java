package com.datarize.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(description = "회원 가입 요청")
public record UserRegisterRequest(

        @Schema(description = "회원 이름", example = "홍길동", required = true)
        String name,

        @Schema(description = "생년월일", example = "1998-03-15", required = true)
        LocalDate birthDate
) {
}
