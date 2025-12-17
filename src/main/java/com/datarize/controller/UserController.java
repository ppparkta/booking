package com.datarize.controller;

import com.datarize.controller.dto.request.UserRegisterRequest;
import com.datarize.service.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "User API", description = "회원가입 및 회원 정보 조회")
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public Long register(@RequestBody UserRegisterRequest request) {
        Long userId = userService.register(request);
        return ResponseEntity.status(201).body(userId).getBody();
    }
}
