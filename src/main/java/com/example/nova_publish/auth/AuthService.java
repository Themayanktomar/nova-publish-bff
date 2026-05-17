package com.example.nova_publish.auth;

import com.example.nova_publish.auth.dto.LoginRequest;
import com.example.nova_publish.auth.dto.LoginResponse;
import com.example.nova_publish.auth.dto.RegisterRequest;
import com.example.nova_publish.auth.dto.RegisterResponse;
import com.example.nova_publish.common.ApiException;
import com.example.nova_publish.mail.EmailService;
import com.example.nova_publish.user.AppUser;
import com.example.nova_publish.user.UserRepository;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TemporaryPasswordGenerator passwordGenerator;
    private final EmailService emailService;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            TemporaryPasswordGenerator passwordGenerator,
            EmailService emailService,
            JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordGenerator = passwordGenerator;
        this.emailService = emailService;
        this.jwtService = jwtService;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }

        String temporaryPassword = passwordGenerator.generate();
        AppUser user = new AppUser(
                request.firstName().trim(),
                request.lastName().trim(),
                normalizedEmail,
                passwordEncoder.encode(temporaryPassword));

        AppUser savedUser = userRepository.save(user);
        emailService.sendTemporaryPassword(savedUser, temporaryPassword);

        return new RegisterResponse(savedUser.getId(), savedUser.getEmail(), "User registered and temporary password email has been triggered");
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        AppUser user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        JwtToken jwtToken = jwtService.generateToken(user);
        return new LoginResponse(jwtToken.token(), "Bearer", jwtToken.expiresAt(), Instant.now());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}
