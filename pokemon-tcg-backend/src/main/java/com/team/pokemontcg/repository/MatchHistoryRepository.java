package com.team.pokemontcg.repository;

import com.team.pokemontcg.entity.MatchHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface MatchHistoryRepository extends JpaRepository<MatchHistory, String> {

    @Query("SELECT m FROM MatchHistory m WHERE m.p1Id = :userId OR m.p2Id = :userId ORDER BY m.endedAt DESC")
    List<MatchHistory> findByPlayerId(@Param("userId") String userId);
}
