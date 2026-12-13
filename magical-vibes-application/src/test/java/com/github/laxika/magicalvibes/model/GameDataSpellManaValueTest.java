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
    @DisplayName("A spell cast with disturb is cast transformed with its front face's mana value")
    void disturbSpellIsCastTransformedWithFrontFaceManaValue() {
        StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, front, playerId, "Back Face", List.of());
        entry.setCastWithDisturb(true);

        assertThat(entry.isCastTransformedNonmodal()).isTrue();
        assertThat(gameData.spellManaValueOf(entry)).isEqualTo(4);
    }

    @Test
    @DisplayName("A modal double-faced card cast as its back face has its back face's mana value")
    void modalBackFaceSpellUsesItsOwnManaValue() {
        Card modalBack = new Card();
        modalBack.setName("Modal Back");
        modalBack.setType(CardType.CREATURE);
        modalBack.setManaCost("{2}{R}{R}{G}{G}");
        Card modalFront = new Card();
        modalFront.setName("Modal Front");
        modalFront.setType(CardType.CREATURE);
        modalFront.setManaCost("{U}");
        modalFront.setBackFaceCard(modalBack);
        modalFront.setModalDoubleFaced(true);
        Card backUp = modalFront.createRuntimeCopyWithFace(modalBack);
        StackEntry entry = new StackEntry(StackEntryType.CREATURE_SPELL, backUp, playerId, "Modal Back", List.of());
        entry.setPhysicalCard(modalFront);
        entry.setCastTransformed(true);

        assertThat(gameData.spellManaValueOf(entry)).isEqualTo(6);
    }

    @Test
    @DisplayName("A spell cast normally has the mana value of its own card")
    void normalSpellUsesItsCardsManaValue() {
        StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, front, playerId, "Front Face", List.of());

        assertThat(gameData.spellManaValueOf(entry)).isEqualTo(4);
    }
}
