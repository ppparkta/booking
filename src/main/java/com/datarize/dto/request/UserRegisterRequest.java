package com.datarize.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import java.time.LocalDate;

@Schema(description = "회원 가입 요청")
public record UserRegisterRequest(

        @Schema(description = "회원 이름", example = "홍길동", required = true)
        @NotBlank
        String name,

        @Schema(description = "생년월일", example = "1998-03-15", required = true)
        @NotNull
        @Past
        LocalDate birthDate
) {
}
