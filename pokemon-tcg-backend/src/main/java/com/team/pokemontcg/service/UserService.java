package com.team.pokemontcg.service;

import com.team.pokemontcg.dto.LoginRequest;
import com.team.pokemontcg.dto.RegisterRequest;
import com.team.pokemontcg.dto.UserResponse;
import com.team.pokemontcg.entity.User;
import com.team.pokemontcg.entity.MatchHistory;
import com.team.pokemontcg.repository.UserRepository;
import com.team.pokemontcg.repository.MatchHistoryRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final MatchHistoryRepository matchHistoryRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, MatchHistoryRepository matchHistoryRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.matchHistoryRepository = matchHistoryRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new IllegalArgumentException("El nombre de usuario ya está registrado");
        }

        String passwordHash = passwordEncoder.encode(request.password());
        String theme = request.theme() != null ? request.theme() : "dark";
        User user = new User(UUID.randomUUID().toString(), request.username(), passwordHash, theme);
        
        User saved = userRepository.save(user);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public UserResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new IllegalArgumentException("Usuario o contraseña incorrectos"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Usuario o contraseña incorrectos");
        }

        return mapToResponse(user);
    }

    @Transactional
    public UserResponse updateTheme(String userId, String currentUsername, String theme) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        
        if (!user.getUsername().equals(currentUsername)) {
            throw new IllegalArgumentException("Acceso no autorizado");
        }

        user.setTheme(theme);
        User saved = userRepository.save(user);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getRanking() {
        return userRepository.findAllByOrderByWinsDesc().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MatchHistory> getPlayerHistory(String userId) {
        return matchHistoryRepository.findByPlayerId(userId);
    }

    private UserResponse mapToResponse(User user) {
        return new UserResponse(
            user.getId(), 
            user.getUsername(), 
            user.getTheme(), 
            user.getWins(), 
            user.getLosses(), 
            user.getCreatedAt()
        );
    }
}
