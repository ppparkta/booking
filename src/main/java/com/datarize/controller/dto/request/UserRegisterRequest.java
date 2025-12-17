package com.datarize.controller.dto.request;

import java.time.LocalDate;

public record UserRegisterRequest(
        String name,
        LocalDate birthDate
) {
}
