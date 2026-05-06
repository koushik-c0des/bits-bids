package com.bitsbids.services;

import com.bitsbids.models.User;
import com.bitsbids.models.Wallet;
import com.bitsbids.repositories.UserRepository;
import com.bitsbids.repositories.WalletRepository;
import com.bitsbids.security.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private static final List<String> VALID_BITS_DOMAINS = List.of(
            "@pilani.bits-pilani.ac.in",
            "@goa.bits-pilani.ac.in",
            "@hyderabad.bits-pilani.ac.in",
            "@dubai.bits-pilani.ac.in",
            "@bits-pilani.ac.in"
    );

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final JwtUtil jwtUtil;
    private final long defaultBalance;

    public AuthService(
            UserRepository userRepository,
            WalletRepository walletRepository,
            JwtUtil jwtUtil,
            @Value("${bitsbids.default-balance}") long defaultBalance) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.jwtUtil = jwtUtil;
        this.defaultBalance = defaultBalance;
    }

    @Transactional
    public String authenticateWithSSO(String email) {
        validateBitsEmail(email);

        User user = userRepository.findByBitsEmail(email)
                .orElseGet(() -> createNewUser(email));

        return jwtUtil.generateToken(user);
    }

    public User getUserFromToken(String token) {
        UUID userId = jwtUtil.extractUserId(token);
        return userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found for token"));
    }

    public void logout(String token) {
        // JWT is stateless — no server-side invalidation for now.
        // A future implementation could use a token blacklist with Redis.
    }

    public void validateBitsEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email cannot be empty");
        }

        String lowerEmail = email.toLowerCase();
        boolean valid = VALID_BITS_DOMAINS.stream()
                .anyMatch(lowerEmail::endsWith);

        if (!valid) {
            throw new IllegalArgumentException("Only BITS email addresses are allowed");
        }
    }

    private User createNewUser(String email) {
        User user = new User();
        user.setBitsEmail(email.toLowerCase());
        user.setDisplayAlias(generateDisplayAlias());
        user = userRepository.save(user);

        Wallet wallet = new Wallet();
        wallet.setUser(user);
        wallet.setBalance(defaultBalance);
        walletRepository.save(wallet);

        return user;
    }

    private String generateDisplayAlias() {
        String shortId = UUID.randomUUID().toString().substring(0, 8);
        return "User-" + shortId;
    }
}
