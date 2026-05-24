package com.team.pokemontcg.engine;

import com.team.pokemontcg.engine.model.BoardState;
import com.team.pokemontcg.engine.model.CardInstance;
import java.util.List;

public interface GameEngineFacade {
    BoardState createGame(String gameId, String p1Id, String p1Username, String p2Id, String p2Username);
    void setupMatch(BoardState board, List<CardInstance> deck1, List<CardInstance> deck2);
    void selectActivePokemon(BoardState board, String playerId, String instanceId);
    void putPokemonOnBench(BoardState board, String playerId, String instanceId);
    void attachEnergy(BoardState board, String playerId, String energyInstanceId, String targetPokemonInstanceId);
    void playTrainerCard(BoardState board, String playerId, String trainerInstanceId, String targetPokemonInstanceId);
    void evolvePokemon(BoardState board, String playerId, String basicInstanceId, String evolutionInstanceId);
    void retreatPokemon(BoardState board, String playerId, String benchInstanceId);
    void attack(BoardState board, String playerId, String attackName);
    void endTurn(BoardState board, String playerId);
    void declareMulligan(BoardState board, String playerId);
    void drawMulliganCard(BoardState board, String playerId);
}
