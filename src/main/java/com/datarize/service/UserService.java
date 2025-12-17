package com.datarize.service;

import com.datarize.controller.dto.request.UserRegisterRequest;
import com.datarize.domain.User;
import com.datarize.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public Long register(UserRegisterRequest request) {
        User user = User.register(
                request.name(),
                request.birthDate()
        );
        return userRepository.save(user).getId();
    }
}
