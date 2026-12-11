package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The kicker a card is cast with is its own, else one perpetually granted to it")
class GameDataKickerTest {

    private GameData gameData;
    private Card card;

    @BeforeEach
    void setUp() {
        gameData = new GameData(UUID.randomUUID(), "kicker", UUID.randomUUID(), "Owner");
        card = new Card();
    }

    @Test
    @DisplayName("A card with neither has no kicker")
    void noKicker() {
        assertThat(gameData.kickerOf(card)).isNull();
        assertThat(gameData.kickerOf(null)).isNull();
    }

    @Test
    @DisplayName("A perpetually granted kicker follows the card's identity")
    void perpetuallyGrantedKicker() {
        KickerEffect offspring = new KickerEffect("{1}", false);
        gameData.grantPerpetualAbility(card.getId(), StaticAbility.of(offspring));

        assertThat(gameData.kickerOf(card)).isEqualTo(offspring);
        assertThat(gameData.kickerOf(new Card())).isNull();
    }

    @Test
    @DisplayName("The card's own kicker comes before a perpetually granted one")
    void ownKickerFirst() {
        KickerEffect own = new KickerEffect("{2}");
        card.addStaticEffect(own);
        gameData.grantPerpetualAbility(card.getId(), StaticAbility.of(new KickerEffect("{1}", false)));

        assertThat(gameData.kickerOf(card)).isEqualTo(own);
    }
}
