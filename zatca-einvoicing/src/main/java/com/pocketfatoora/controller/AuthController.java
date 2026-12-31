package com.pocketfatoora.controller;

import com.pocketfatoora.entity.User;
import com.pocketfatoora.repository.UserRepository;
import com.pocketfatoora.security.JwtAuthFilter;
import com.pocketfatoora.security.JwtUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthController(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody Map<String, Object> body) {
        String email = String.valueOf(body.get("email")).trim().toLowerCase();
        String password = String.valueOf(body.get("password"));

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already registered");
        }
        if (password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters");
        }

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        // egsUnitId stays null until onboarding
        user = userRepository.save(user);

        String token = jwtUtil.generateToken(user.getId(), null, user.getEmail());
        return ResponseEntity.ok(Map.of(
                "token", token,
                "userId", user.getId(),
                "email", user.getEmail()
        ));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        String email = body.get("email").trim().toLowerCase();
        String password = body.get("password");

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        String token = jwtUtil.generateToken(user.getId(), user.getEgsUnitId(), user.getEmail());
        Map<String, Object> res = new HashMap<>();
        res.put("token", token);
        res.put("userId", user.getId());
        res.put("email", user.getEmail());
        res.put("egsUnitId", user.getEgsUnitId());
        return ResponseEntity.ok(res);
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof JwtAuthFilter.AuthPrincipal) {
            JwtAuthFilter.AuthPrincipal p = (JwtAuthFilter.AuthPrincipal) principal;
            User user = userRepository.findById(p.getUserId())
                    .orElseThrow(() -> new IllegalArgumentException("User not found"));

            Map<String, Object> res = new HashMap<>();
            res.put("userId", user.getId());
            res.put("email", user.getEmail());
            res.put("egsUnitId", user.getEgsUnitId());
            return ResponseEntity.ok(res);
        }
        throw new IllegalArgumentException("Not authenticated");
    }
}