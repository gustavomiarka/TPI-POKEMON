package com.team.pokemontcg.controller;

import com.team.pokemontcg.dto.LoginRequest;
import com.team.pokemontcg.dto.RegisterRequest;
import com.team.pokemontcg.dto.UserResponse;
import com.team.pokemontcg.dto.AuthResponse;
import com.team.pokemontcg.config.JwtUtils;
import com.team.pokemontcg.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Controller exposing REST endpoints for user identity management,
 * authentication, and profiles.
 * Provides APIs for registration, login, ranking, match histories, and theme
 * configuration.
 * Fully developed and documented in English as per rules.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final JwtUtils jwtUtils;

    /**
     * Constructs a new UserController with the required UserService.
     *
     * @param userService the user service to handle registration, login, and
     *                    profile operations
     */
    public UserController(UserService userService, JwtUtils jwtUtils) {
        this.userService = userService;
        this.jwtUtils = jwtUtils;
    }

    /**
     * Registers a new user in the system, validates constraints, and generates an
     * access token.
     *
     * @param request the registration details (username, password, theme)
     * @return a ResponseEntity containing the authentication details and JWT token
     */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse response = userService.register(request);
        String token = jwtUtils.generateToken(response.username(), response.id());
        return ResponseEntity.status(HttpStatus.CREATED).body(new AuthResponse(response, token));
    }

    /**
     * Logins an existing user into the system by matching hashed password and
     * username. Generates an access token.
     *
     * @param request the login credentials (username, password)
     * @return a ResponseEntity containing the authentication details and JWT token
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        UserResponse response = userService.login(request);
        String token = jwtUtils.generateToken(response.username(), response.id());
        return ResponseEntity.ok(new AuthResponse(response, token));
    }

    /**
     * Updates the UI customization theme for a specific user.
     * Enforces that the authenticated caller matches the target user account.
     *
     * @param id    the unique ID of the user to update
     * @param theme the new theme name (e.g. "dark", "light")
     * @return a ResponseEntity containing the updated user details
     */
    @PutMapping("/{id}/theme")
    public ResponseEntity<UserResponse> updateTheme(@PathVariable String id, @RequestParam String theme) {
        String currentUsername = org.springframework.security.core.context.SecurityContextHolder.getContext()
                .getAuthentication().getName();
        UserResponse response = userService.updateTheme(id, currentUsername, theme);
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves the ranking leaderboard list of users sorted by their total wins.
     *
     * @return a ResponseEntity containing the list of ranked users
     */
    @GetMapping("/ranking")
    public ResponseEntity<java.util.List<UserResponse>> getRanking() {
        return ResponseEntity.ok(userService.getRanking());
    }

    /**
     * Retrieves the match history details for a specific player.
     * Note: Enforces Spring Security authentication on the endpoint.
     *
     * @param userId the unique identifier of the player
     * @return a ResponseEntity containing the list of player's match history
     *         entries
     */
    @GetMapping("/{userId}/history")
    public ResponseEntity<java.util.List<com.team.pokemontcg.entity.MatchHistory>> getPlayerHistory(
            @PathVariable String userId) {
        return ResponseEntity.ok(userService.getPlayerHistory(userId));
    }

    /**
     * Exception handler for IllegalArgumentException (e.g. duplicate username,
     * wrong credentials), returning a 400 status.
     *
     * @param ex the IllegalArgumentException thrown
     * @return a ResponseEntity containing the error map with 400 Bad Request status
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgument(IllegalArgumentException ex) {
        Map<String, String> errors = new HashMap<>();
        errors.put("error", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errors);
    }

    /**
     * Exception handler for MethodArgumentNotValidException to translate Spring
     * validation failures (e.g., field length, null checks)
     * into a detailed bad request response showing each faulty field.
     *
     * @param ex the validation exception thrown
     * @return a ResponseEntity containing the map of field validation error
     *         messages and a 400 Bad Request status
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errors);
    }
}
