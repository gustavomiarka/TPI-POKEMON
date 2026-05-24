package com.team.pokemontcg.engine.trainer;


import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import jakarta.annotation.PostConstruct;

/**
 * A registry for all TrainerEffectHandler implementations.
 * This class automatically collects all beans that implement TrainerEffectHandler
 * and makes them available for lookup by their strategy ID.
 * It ensures that the correct effect logic is applied when a trainer card is played.
 */
@Component
public class TrainerEffectRegistry {

    private final List<TrainerEffectHandler> handlers;
    private Map<String, TrainerEffectHandler> handlerMap;

    /**
     * Constructs the TrainerEffectRegistry with a list of all TrainerEffectHandler beans.
     * Spring automatically injects all beans implementing the TrainerEffectHandler interface.
     *
     * @param handlers A list of all available TrainerEffectHandler implementations.
     */
    public TrainerEffectRegistry(List<TrainerEffectHandler> handlers) {
        this.handlers = handlers;
    }

    /**
     * Initializes the handler map after all dependencies have been injected.
     * This method is called once after the bean has been constructed.
     * It populates the handlerMap for efficient lookup of trainer effects by their strategy ID.
     */
    @PostConstruct
    public void init() {
        handlerMap = handlers.stream()
                .collect(Collectors.toMap(TrainerEffectHandler::getStrategyId, Function.identity()));
    }

    /**
     * Retrieves a TrainerEffectHandler by its unique strategy ID.
     *
     * @param strategyId The unique identifier for the trainer effect (e.g., "POTION", "SWITCH_POKEMON").
     * @return An Optional containing the TrainerEffectHandler if found, otherwise an empty Optional.
     */
    public Optional<TrainerEffectHandler> getHandler(String strategyId) {
        return Optional.ofNullable(handlerMap.get(strategyId));
    }

    /**
     * Checks if a handler exists for the given strategy ID.
     *
     * @param strategyId The unique identifier for the trainer effect.
     * @return true if a handler exists, false otherwise.
     */
    public boolean hasHandler(String strategyId) {
        return handlerMap.containsKey(strategyId);
    }
}
