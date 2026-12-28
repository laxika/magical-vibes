package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
@DisplayName("What an AI remembers of the abilities it activated in a step")
class ActivationMemoryTest extends HardAiDecisionEngineTestSupport {

    private final ActivationMemory memory = new ActivationMemory();
    private Permanent bears;

    @BeforeEach
    void activateFromAPosition() {
        bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Forest()));
        giveAiPriority(player1);
        memory.remember(bears.getId(), 0, now());
    }

    private ActivationMemory.Position now() {
        return ActivationMemory.Position.of(gd, harness.getGameQueryService());
    }

    private boolean wasActivated() {
        return memory.wasActivatedFrom(bears.getId(), 0, now());
    }

    @Test
    @DisplayName("An ability was activated from the same position, another ability of the permanent wasn't")
    void remembersTheAbilityInTheSamePosition() {
        assertThat(memory.isEmpty(gd)).isFalse();
        assertThat(wasActivated()).isTrue();
        assertThat(memory.wasActivatedFrom(bears.getId(), 1, now())).isFalse();
    }

    @Test
    @DisplayName("A tapped permanent, a counter, mana, life, or a card drawn makes another position")
    void anyOfTheseChangesThePosition() {
        bears.tap();
        assertThat(wasActivated()).isFalse();
        bears.untap();
        assertThat(wasActivated()).isTrue();

        bears.setCounterCount(CounterType.CHARGE, 1);
        assertThat(wasActivated()).isFalse();
        bears.setCounterCount(CounterType.CHARGE, 0);

        harness.addMana(player1, ManaColor.RED, 1);
        assertThat(wasActivated()).isFalse();
        gd.playerManaPools.get(player1.getId()).clear();
        assertThat(wasActivated()).isTrue();

        harness.setLife(player2, 7);
        assertThat(wasActivated()).isFalse();
        harness.setLife(player2, 20);

        harness.setHand(player1, List.of());
        assertThat(wasActivated()).isFalse();
    }

    @Test
    @DisplayName("Nothing is remembered in a later step")
    void forgetsInALaterStep() {
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

        assertThat(memory.isEmpty(gd)).isTrue();
        assertThat(wasActivated()).isFalse();
    }
}
