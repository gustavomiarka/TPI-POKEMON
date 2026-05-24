package com.team.pokemontcg.repository;

import com.team.pokemontcg.entity.Deck;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DeckRepository extends JpaRepository<Deck, String> {
    List<Deck> findByUserId(String userId);
}
