package javaweb.project.service.impl;

import javaweb.project.dto.request.*;
import javaweb.project.dto.response.AuthResponse;
import javaweb.project.dto.response.UserResponse;
import javaweb.project.entity.TokenBlacklist;
import javaweb.project.entity.User;
import javaweb.project.enums.RoleEnum;
import javaweb.project.exception.ConflictException;
import javaweb.project.exception.ResourceNotFoundException;
import javaweb.project.repository.TokenBlacklistRepository;
import javaweb.project.repository.UserRepository;
import javaweb.project.security.jwt.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final TokenBlacklistRepository tokenBlacklistRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;

    // ===== FR-01: Login =====
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String accessToken = jwtUtil.generateAccessToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .user(mapToUserResponse(user))
                .build();
    }

    // ===== FR-04: Register Patient =====
    @Transactional
    public UserResponse registerPatient(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ConflictException("Username already exists");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Email already exists");
        }

        User user = User.builder()
                .username(request.getUsername())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .fullName(request.getFullName())
                .phone(request.getPhone())
                .role(RoleEnum.PATIENT)
                .isActive(true)
                .build();

        return mapToUserResponse(userRepository.save(user));
    }

    // ===== FR-02: Refresh Token =====
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();

        if (jwtUtil.isTokenExpired(refreshToken)) {
            throw new IllegalStateException("Refresh token has expired");
        }
        if (!"refresh".equals(jwtUtil.extractTokenType(refreshToken))) {
            throw new IllegalStateException("Invalid token type");
        }

        String username = jwtUtil.extractUsername(refreshToken);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String newAccessToken = jwtUtil.generateAccessToken(user);
        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .user(mapToUserResponse(user))
                .build();
    }

    // ===== FR-03: Logout / Revoke Token =====
    @Transactional
    public void logout(String bearerToken) {
        if (bearerToken == null || !bearerToken.startsWith("Bearer ")) {
            throw new IllegalStateException("Invalid authorization header");
        }
        String token = bearerToken.substring(7);

        if (tokenBlacklistRepository.existsByTokenString(token)) {
            throw new IllegalStateException("Token already revoked");
        }

        LocalDateTime expiresAt = jwtUtil.extractExpiration(token)
                .toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();

        tokenBlacklistRepository.save(TokenBlacklist.builder()
                .tokenString(token)
                .expiresAt(expiresAt)
                .build());

        log.info("[AUTH] Token revoked for user: {}", jwtUtil.extractUsername(token));
    }

    // ===== FR-10: Change Password =====
    @Transactional
    public void changePassword(String username, ChangePasswordRequest request) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new IllegalStateException("Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        log.info("[AUTH] Password changed for user: {}", username);
    }

    public UserResponse mapToUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .role(user.getRole())
                .isActive(user.getIsActive())
                .createdAt(user.getCreatedAt())
                .build();
    }
}