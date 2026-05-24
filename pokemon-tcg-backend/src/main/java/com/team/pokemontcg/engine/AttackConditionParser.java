package com.team.pokemontcg.engine;

import com.team.pokemontcg.engine.model.AttackCondition;
import com.team.pokemontcg.engine.model.AttackContextSnapshot;
import com.team.pokemontcg.engine.model.EnergyType;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser for extracting conditional attack modifiers from attack text.
 * Parses Pokémon TCG attack descriptions to extract conditional damage bonuses,
 * status effects, and coin flip requirements.
 *
 * Examples parsed:
 * - "If defending Pokémon is Grass, this attack does 20 more damage"
 * - "Paralyzed the defending Pokémon"
 * - "Flip a coin. If heads, 30 more damage"
 */
public class AttackConditionParser {
    
    // Regex patterns for condition detection
    private static final Pattern TYPE_BONUS_PATTERN = Pattern.compile(
        "(?i)if\\s+(?:the\\s+)?defending\\s+pok[eé]mon\\s+is\\s+([A-Za-z]+)[,.]?\\s+(?:this\\s+attack\\s+does\\s+)?(?:[+]|plus\\s+)?(\\d+)?\\s*(?:more|additional)?\\s*damage",
        Pattern.CASE_INSENSITIVE
    );
    
    private static final Pattern STATUS_EFFECT_PATTERN = Pattern.compile(
        "(?i)(?:paralyzed|puts asleep|put asleep|poisons|poisoned|confuses|confused)\\s+(?:the\\s+)?(?:defending|opponent'?s?)\\s+(?:pokémon|pokemon)",
        Pattern.CASE_INSENSITIVE
    );
    
    private static final Pattern COIN_FLIP_PATTERN = Pattern.compile(
        "(?i)(?:flip\\s+a\\s+coin|toss\\s+a\\s+coin|coin\\s+flip)",
        Pattern.CASE_INSENSITIVE
    );
    
    /**
     * Parses attack text and extracts all conditional modifiers.
     * @param attackText The full attack description text
     * @return List of parsed attack conditions, empty if no conditions found
     */
    public static List<AttackCondition> parseConditions(String attackText) {
        List<AttackCondition> conditions = new ArrayList<>();
        
        if (attackText == null || attackText.isEmpty()) {
            return conditions;
        }
        
        // Parse type-based damage bonus
        parseTypeBonusCondition(attackText).ifPresent(conditions::add);
        
        // Parse status effect conditions
        parseStatusEffectConditions(attackText).forEach(conditions::add);
        
        // Parse coin flip conditions
        if (hasCoinFlipCondition(attackText)) {
            conditions.add(createCoinFlipCondition());
        }
        
        return conditions;
    }
    
    /**
     * Parses type-based damage bonus like "If defending is Grass, +20 damage"
     */
    private static java.util.Optional<AttackCondition> parseTypeBonusCondition(String text) {
        Matcher matcher = TYPE_BONUS_PATTERN.matcher(text);
        
        if (!matcher.find()) {
            return java.util.Optional.empty();
        }
        
        String typeStr = matcher.group(1).toUpperCase();
        int damageBonus = 0;
        if (matcher.group(2) != null) {
            damageBonus = Integer.parseInt(matcher.group(2));
        } else {
            damageBonus = extractDamageBonus(text, matcher.start());
        }
        
        if (damageBonus <= 0) {
            damageBonus = 20; // Default if not explicitly stated
        }
        
        final int finalDamageBonus = damageBonus;
        
        AttackCondition condition = new AttackCondition(
            "If defending Pokémon is " + typeStr + ", +" + damageBonus + " damage",
            snapshot -> {
                EnergyType defenderType = snapshot.getDefenderType();
                return defenderType != null && defenderType.name().equalsIgnoreCase(typeStr);
            },
            finalDamageBonus,
            null
        );
        
        return java.util.Optional.of(condition);
    }
    
    /**
     * Parses status effect conditions like "Paralyzes the opponent"
     */
    private static List<AttackCondition> parseStatusEffectConditions(String text) {
        List<AttackCondition> statusConditions = new ArrayList<>();
        Matcher matcher = STATUS_EFFECT_PATTERN.matcher(text);
        
        while (matcher.find()) {
            String effectText = matcher.group().toLowerCase();
            String statusEffect = extractStatusEffect(effectText);
            
            if (statusEffect != null) {
                AttackCondition condition = new AttackCondition(
                    "Apply " + statusEffect + " to defending Pokémon",
                    snapshot -> true, // Status effects always apply
                    0,
                    statusEffect
                );
                statusConditions.add(condition);
            }
        }
        
        return statusConditions;
    }
    
    /**
     * Detects if attack text contains coin flip requirement
     */
    private static boolean hasCoinFlipCondition(String text) {
        return COIN_FLIP_PATTERN.matcher(text).find();
    }
    
    /**
     * Creates a coin flip condition that applies bonus damage if heads
     */
    private static AttackCondition createCoinFlipCondition() {
        return new AttackCondition(
            "Flip a coin. If heads, apply bonus damage",
            AttackContextSnapshot::coinFlipResult,
            30, // Default bonus for coin flip (varies by card)
            null
        );
    }
    
    /**
     * Extracts the numeric damage bonus from text.
     * Looks for patterns like "+20", "20 more", "30 additional"
     */
    private static int extractDamageBonus(String text, int startIndex) {
        Pattern bonusPattern = Pattern.compile("([+]?)(\\d+)\\s+(?:more\\s+)?damage", Pattern.CASE_INSENSITIVE);
        Matcher matcher = bonusPattern.matcher(text.substring(startIndex));
        
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(2));
        }
        
        return 0;
    }
    
    /**
     * Converts status effect text to status enum value.
     * Examples: "paralyzed" → "PARALYZED", "puts asleep" → "ASLEEP"
     */
    private static String extractStatusEffect(String statusText) {
        if (statusText.contains("paralyz")) {
            return "PARALYZED";
        } else if (statusText.contains("asleep") || statusText.contains("put asleep")) {
            return "ASLEEP";
        } else if (statusText.contains("poison")) {
            return "POISONED";
        } else if (statusText.contains("confus")) {
            return "CONFUSED";
        }
        return null;
    }
}
