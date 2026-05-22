package com.helpdesk.api;

import com.helpdesk.api.dto.AuthRequest;
import com.helpdesk.api.dto.AuthResponse;
import com.helpdesk.domain.entity.AppUser;
import com.helpdesk.domain.repository.AppUserRepository;
import com.helpdesk.security.JwtUtils;
import com.helpdesk.security.Role;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth")
public class AuthApiController {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    public AuthApiController(AppUserRepository appUserRepository,
                             PasswordEncoder passwordEncoder,
                             JwtUtils jwtUtils) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
    }

    @PostMapping("/register")
    @Operation(summary = "Реєстрація нового користувача")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody AuthRequest request) {
        if (appUserRepository.findByEmail(request.email()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email вже зайнятий");
        }
        AppUser user = new AppUser(request.email(), Role.USER);
        user.setPassword(passwordEncoder.encode(request.password()));
        appUserRepository.save(user);

        String token = jwtUtils.generateToken(user.getEmail(), user.getRole().name());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AuthResponse(token, user.getEmail(), user.getRole().name()));
    }

    @PostMapping("/login")
    @Operation(summary = "Вхід — повертає JWT токен")
    public AuthResponse login(@Valid @RequestBody AuthRequest request) {
        AppUser user = appUserRepository.findByEmail(request.email())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Невірний email або пароль"));

        if (user.getPassword() == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Невірний email або пароль");
        }

        String token = jwtUtils.generateToken(user.getEmail(), user.getRole().name());
        return new AuthResponse(token, user.getEmail(), user.getRole().name());
    }
}
