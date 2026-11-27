package com.careerspring.portal.service;

import com.careerspring.portal.dto.ApiDtos.AuthResponse;
import com.careerspring.portal.dto.ApiDtos.LoginRequest;
import com.careerspring.portal.dto.ApiDtos.RegisterRequest;
import com.careerspring.portal.dto.ApiDtos.UserResponse;
import com.careerspring.portal.exception.ApiException;
import com.careerspring.portal.model.AppUser;
import com.careerspring.portal.model.Role;
import com.careerspring.portal.repository.UserRepository;
import com.careerspring.portal.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with that email already exists.");
        }
        String companyName = request.companyName() == null ? null : request.companyName().trim();
        if (request.role() == Role.EMPLOYER && (companyName == null || companyName.isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Company name is required for employer accounts.");
        }
        AppUser user = userRepository.save(new AppUser(
                request.fullName().trim(), email, passwordEncoder.encode(request.password()),
                request.role(), companyName));
        return response(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        AppUser user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .filter(account -> passwordEncoder.matches(request.password(), account.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect."));
        return response(user);
    }

    private AuthResponse response(AppUser user) {
        return new AuthResponse(jwtService.createToken(user), new UserResponse(
                user.getId(), user.getFullName(), user.getEmail(), user.getRole(), user.getCompanyName()));
    }
}
