package com.team.pokemontcg.repository;

import com.team.pokemontcg.entity.CardCache;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CardCacheRepository extends JpaRepository<CardCache, String> {

    @Query("SELECT c FROM CardCache c WHERE LOWER(c.name) LIKE LOWER(CONCAT('%', :query, '%'))")
    List<CardCache> searchByName(@Param("query") String query);
}
