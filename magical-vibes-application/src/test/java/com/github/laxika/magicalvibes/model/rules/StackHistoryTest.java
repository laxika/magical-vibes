package com.github.laxika.magicalvibes.model.rules;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class StackHistoryTest {

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Test
    @DisplayName("A crime is the committing player's")
    void crimeIsTheCommittingPlayers() {
        TurnHistory history = TurnHistory.EMPTY.append(new ActionEvent.CrimeCommitted(alice), alice);

        assertThat(StackHistory.committedCrime(history, alice)).isTrue();
        assertThat(StackHistory.committedCrime(history, bob)).isFalse();
        assertThat(StackHistory.committedCrime(history, null)).isFalse();
    }

    @Test
    @DisplayName("Only a creature spell countered by an opponent's spell or ability counts")
    void creatureSpellCounteredByAnOpponent() {
        TurnHistory own = TurnHistory.EMPTY.append(new SpellEvent.SpellCountered(alice, alice, true), alice);
        TurnHistory noncreature = TurnHistory.EMPTY.append(new SpellEvent.SpellCountered(alice, bob, false), alice);
        TurnHistory unknown = TurnHistory.EMPTY.append(new SpellEvent.SpellCountered(alice, null, true), alice);
        TurnHistory byBob = TurnHistory.EMPTY.append(new SpellEvent.SpellCountered(alice, bob, true), alice);

        assertThat(StackHistory.creatureSpellCounteredByOpponent(own, alice)).isFalse();
        assertThat(StackHistory.creatureSpellCounteredByOpponent(noncreature, alice)).isFalse();
        assertThat(StackHistory.creatureSpellCounteredByOpponent(unknown, alice)).isFalse();
        assertThat(StackHistory.creatureSpellCounteredByOpponent(byBob, alice)).isTrue();
        assertThat(StackHistory.creatureSpellCounteredByOpponent(byBob, bob)).isFalse();
    }
}
