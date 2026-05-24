package com.team.pokemontcg;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team.pokemontcg.controller.CardController;
import com.team.pokemontcg.engine.model.CardTemplate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest
public class SearchTest {

    @Autowired
    private CardController cardController;

    @Test
    public void testSearch() {
        try {
            List<CardTemplate> results = cardController.search("").getBody();
            ObjectMapper mapper = new ObjectMapper();
            String json = mapper.writeValueAsString(results);
            json = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(results);
            System.out.println(json);
            System.out.println("SUCCESS JSON!");
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException(e);
        }
    }
}
