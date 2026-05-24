package com.team.pokemontcg.repository;

import com.team.pokemontcg.entity.BotMemory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for BotMemory entities.
 * Fully documented in English.
 */
public interface BotMemoryRepository extends JpaRepository<BotMemory, String> {
    List<BotMemory> findByUserId(String userId);
    Optional<BotMemory> findByUserIdAndMetricName(String userId, String metricName);
}
