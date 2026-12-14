package com.linkly.service;

import com.linkly.dto.user.ChangePasswordRequest;
import com.linkly.dto.user.UpdateProfileRequest;
import com.linkly.dto.user.UserDto;
import com.linkly.entity.User;
import com.linkly.exception.BadRequestException;
import com.linkly.exception.ResourceNotFoundException;
import com.linkly.mapper.UserMapper;
import com.linkly.repository.RefreshTokenRepository;
import com.linkly.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    @Transactional(readOnly = true)
    public UserDto getProfile(UUID userId) {
        User user = findByIdOrThrow(userId);
        return userMapper.toDto(user);
    }

    @Transactional
    public UserDto updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = findByIdOrThrow(userId);
        user.setName(request.name().trim());
        return userMapper.toDto(userRepository.save(user));
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = findByIdOrThrow(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllByUserId(userId);
    }

    @Transactional(readOnly = true)
    public User findByIdOrThrow(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
