package com.team.pokemontcg.dto;

import com.team.pokemontcg.engine.model.CardTemplate;
import com.team.pokemontcg.engine.model.CardInstance;
import com.team.pokemontcg.engine.model.Attack;
import java.util.List;
import java.util.stream.Collectors;

public record CardInstanceDto(
    String instanceId,
    String cardId,
    String name,
    String supertype,
    List<String> subtypes,
    int hp,
    int remainingHp,
    int damageCounters,
    List<CardInstanceDto> attachedEnergies,
    CardInstanceDto attachedTool,
    List<String> activeEffects,
    CardInstanceDto evolvedFrom,
    String imageUrl,
    List<Attack> attacks
) {
    public static CardInstanceDto from(CardInstance instance) {
        if (instance == null) {
            return null;
        }
        
        CardTemplate template = instance.getTemplate();
        
        List<CardInstanceDto> attachedEnergies = instance.getAttachedEnergies().stream()
                .map(CardInstanceDto::from)
                .collect(Collectors.toList());

        CardInstanceDto attachedTool = from(instance.getAttachedTool());
        CardInstanceDto evolvedFrom = from(instance.getEvolvedFrom());

        List<String> activeEffects = instance.getActiveEffects().keySet().stream()
                .map(Enum::name)
                .collect(Collectors.toList());

        return new CardInstanceDto(
            instance.getInstanceId(),
            template.id(),
            template.name(),
            template.supertype().name(),
            template.subtypes(),
            template.hp(),
            instance.getRemainingHP(),
            instance.getDamageCounters(),
            attachedEnergies,
            attachedTool,
            activeEffects,
            evolvedFrom,
            template.imageUrl(),
            template.attacks()
        );
    }
}
