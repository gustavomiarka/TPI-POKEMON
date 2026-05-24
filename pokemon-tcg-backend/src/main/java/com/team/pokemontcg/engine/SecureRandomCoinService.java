package com.team.pokemontcg.engine;

import java.security.SecureRandom;
import org.springframework.stereotype.Service;

@Service
public class SecureRandomCoinService implements CoinService {
    private final SecureRandom random = new SecureRandom();

    @Override
    public boolean flip() {
        return random.nextBoolean();
    }
}
