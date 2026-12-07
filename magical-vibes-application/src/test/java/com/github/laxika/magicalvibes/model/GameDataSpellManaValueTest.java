package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("GameData.spellManaValueOf")
class GameDataSpellManaValueTest {

    private GameData gameData;
    private UUID playerId;
    private Card front;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "test", playerId, "Player 1");
        Card back = new Card();
        back.setName("Back Face");
        back.setType(CardType.ENCHANTMENT);
        front = new Card();
        front.setName("Front Face");
        front.setType(CardType.BATTLE);
        front.setManaCost("{2}{R}{G}");
        front.setBackFaceCard(back);
    }

    @Test
    @DisplayName("A spell cast transformed has its front face's mana value although its back face is up")
    void transformedSpellUsesFrontFaceManaValue() {
        Card backUp = front.createRuntimeCopyWithFace(front.getBackFaceCard());
        StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, backUp, playerId, "Back Face", List.of());
        entry.setPhysicalCard(front);
        entry.setCastTransformed(true);

        assertThat(gameData.spellManaValueOf(entry)).isEqualTo(4);
    }

    @Test
    @DisplayName("A spell cast normally has the mana value of its own card")
    void normalSpellUsesItsCardsManaValue() {
        StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, front, playerId, "Front Face", List.of());

        assertThat(gameData.spellManaValueOf(entry)).isEqualTo(4);
    }
}
