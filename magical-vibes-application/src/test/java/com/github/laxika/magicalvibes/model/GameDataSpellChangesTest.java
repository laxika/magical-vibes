package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The text and color changes made to a spell last until it leaves the stack without resolving")
class GameDataSpellChangesTest {

    private GameData gameData;
    private Card card;
    private StackEntry spell;

    @BeforeEach
    void setUp() {
        UUID playerId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "test", playerId, "Player 1");
        card = new Card();
        card.setName("Grizzly Bears");
        card.setType(CardType.CREATURE);
        spell = new StackEntry(StackEntryType.CREATURE_SPELL, card, playerId, "Grizzly Bears", List.of());
        gameData.stack.add(spell);
        gameData.spellTextReplacements.put(card.getId(), new ArrayList<>(List.of(new TextReplacement("red", "green"))));
        gameData.spellColorOverrides.put(card.getId(), Set.of(CardColor.BLUE));
    }

    @Test
    @DisplayName("A spell that is countered loses its changes")
    void changesEndWhenTheSpellIsCountered() {
        gameData.stack.remove(spell);

        assertThat(gameData.spellTextReplacements).isEmpty();
        assertThat(gameData.spellColorOverrides).isEmpty();
    }

    @Test
    @DisplayName("A resolving spell keeps its changes for the permanent it becomes")
    void changesOutlastAResolvingSpell() {
        gameData.removeResolvingSpellFromStack(spell);

        assertThat(gameData.stack).isEmpty();
        assertThat(gameData.spellTextReplacements).containsKey(card.getId());
        assertThat(gameData.spellColorOverrides).containsKey(card.getId());
    }

    @Test
    @DisplayName("Another spell leaving the stack doesn't end the changes")
    void changesOutlastAnotherSpell() {
        Card other = new Card();
        other.setName("Llanowar Elves");
        StackEntry otherSpell = new StackEntry(StackEntryType.CREATURE_SPELL, other, UUID.randomUUID(),
                "Llanowar Elves", List.of());
        gameData.stack.add(otherSpell);

        gameData.stack.remove(otherSpell);

        assertThat(gameData.spellTextReplacements).containsKey(card.getId());
    }
}
