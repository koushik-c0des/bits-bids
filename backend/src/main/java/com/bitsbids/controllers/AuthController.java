package com.bitsbids.controllers;

import com.bitsbids.dto.AuthResponse;
import com.bitsbids.dto.UserProfileResponse;
import com.bitsbids.models.User;
import com.bitsbids.repositories.WalletRepository;
import com.bitsbids.services.AuthService;
import com.bitsbids.security.JwtUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "BITS Email SSO authentication endpoints")
public class AuthController {

    private final AuthService authService;
    private final JwtUtil jwtUtil;
    private final WalletRepository walletRepository;

    public AuthController(AuthService authService, JwtUtil jwtUtil, WalletRepository walletRepository) {
        this.authService = authService;
        this.jwtUtil = jwtUtil;
        this.walletRepository = walletRepository;
    }

    @GetMapping("/login")
    @Operation(summary = "Initiate BITS Email SSO login flow")
    public ResponseEntity<Map<String, String>> login() {
        // In dev mode, redirect to a mock SSO page.
        // In production, this would redirect to the BITS SSO provider.
        return ResponseEntity.ok(Map.of(
                "message", "Redirect to SSO. In dev mode, use /api/auth/callback?email=your@pilani.bits-pilani.ac.in",
                "callbackUrl", "/api/auth/callback"
        ));
    }

    @GetMapping("/callback")
    @Operation(summary = "Handle SSO callback and issue JWT")
    public ResponseEntity<AuthResponse> callback(@RequestParam String email) {
        String token = authService.authenticateWithSSO(email);

        User user = authService.getUserFromToken(token);

        AuthResponse response = new AuthResponse(
                token,
                user.getId(),
                user.getBitsEmail(),
                user.getDisplayAlias()
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout and invalidate session token")
    public ResponseEntity<Map<String, String>> logout(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            authService.logout(token);
        }
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user profile")
    public ResponseEntity<UserProfileResponse> me(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.substring(7);
        User user = authService.getUserFromToken(token);

        Long walletBalance = walletRepository.findByUserId(user.getId())
                .map(w -> w.getBalance())
                .orElse(0L);

        UserProfileResponse profile = new UserProfileResponse(
                user.getId(),
                user.getDisplayAlias(),
                user.getBitsEmail(),
                walletBalance
        );
        return ResponseEntity.ok(profile);
    }
}
