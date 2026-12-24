package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.d.DustOfMoments;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.github.laxika.magicalvibes.testutil.ExtraTurnFixtures.extraTurnPlayers;
import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RegenerationsRestored.class, DustOfMoments.class})
class RegenerationsRestoredTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with twelve time counters")
    void entersWithTwelveTimeCounters() {
        Permanent source = harness.enterBattlefieldAndReturn(player1, new RegenerationsRestored());

        assertThat(source.getCounterCount(CounterType.TIME)).isEqualTo(12);
    }

    @Test
    @DisplayName("Removing a time counter scries 1 and gains 1 life")
    void removingTimeCounterScriesAndGainsLife() {
        harness.setLibrary(player1, java.util.List.of());
        Permanent source = harness.addToBattlefieldAndReturn(player1, new RegenerationsRestored());
        source.setCounterCount(CounterType.TIME, 2);
        harness.setLife(player1, 20);

        harness.removeCounters(source, CounterType.TIME, 1);
        resolveAllTriggers();

        assertThat(source.getCounterCount(CounterType.TIME)).isEqualTo(1);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(21);
        harness.assertOnBattlefield(player1, "Regenerations Restored");
    }

    @Test
    @DisplayName("Removing the last time counter exiles it and takes an extra turn")
    void removingLastTimeCounterExilesItAndQueuesAnExtraTurn() {
        harness.setLibrary(player1, java.util.List.of());
        Permanent source = harness.addToBattlefieldAndReturn(player1, new RegenerationsRestored());
        source.setCounterCount(CounterType.TIME, 1);

        harness.removeCounters(source, CounterType.TIME, 1);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Regenerations Restored");
        assertThat(extraTurnPlayers(gd)).containsExactly(player1.getId());
    }

    @Test
    @DisplayName("Upkeep removes one counter and gains 1 life without exiling it")
    void upkeepRemovesOneCounterAndGainsOneLifeWithoutExiling() {
        harness.setLibrary(player1, List.of());
        Permanent source = harness.enterBattlefieldAndReturn(player1, new RegenerationsRestored());
        harness.setLife(player1, 20);

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(source.getCounterCount(CounterType.TIME)).isEqualTo(11);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(21);
        harness.assertOnBattlefield(player1, "Regenerations Restored");
        assertThat(gd.extraTurns).isEmpty();
    }

    @Test
    @DisplayName("Removing several counters at once scries once and gains 1 life")
    void removingSeveralCountersAtOnceScriesOnceAndGainsOneLife() {
        RegenerationsRestored top = new RegenerationsRestored();
        RegenerationsRestored bottom = new RegenerationsRestored();
        harness.setLibrary(player1, List.of(top, bottom));
        Permanent source = harness.addToBattlefieldAndReturn(player1, new RegenerationsRestored());
        source.setCounterCount(CounterType.TIME, 12);
        harness.setLife(player1, 20);

        harness.removeCounters(source, CounterType.TIME, 3);
        resolveAllTriggers();

        PendingInteraction.Scry scry = gd.interaction.activeInteraction(PendingInteraction.Scry.class);
        assertThat(scry).isNotNull();
        assertThat(scry.cards()).containsExactly(top);
        gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(), List.of(0)));
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bottom, top);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(21);
        harness.assertOnBattlefield(player1, "Regenerations Restored");
        assertThat(gd.extraTurns).isEmpty();
    }

    @Test
    @DisplayName("Removing the last counter outside upkeep queues both triggered abilities")
    void removingLastCounterOutsideUpkeepQueuesBothTriggeredAbilities() {
        harness.setLibrary(player1, List.of());
        Permanent source = harness.addToBattlefieldAndReturn(player1, new RegenerationsRestored());
        source.setCounterCount(CounterType.TIME, 1);
        harness.setHand(player2, List.of(new DustOfMoments()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.ensurePriority(player2);

        harness.castModalInstant(player2, 0, 0, List.of());
        harness.passBothPriorities();

        assertThat(source.getCounterCount(CounterType.TIME)).isZero();
        assertThat(gd.stack).hasSize(2);
        harness.assertOnBattlefield(player1, "Regenerations Restored");
        assertThat(gd.extraTurns).isEmpty();
    }

    @Test
    @DisplayName("Upkeep doesn't trigger when it has no time counters")
    void upkeepDoesNotTriggerWhenThereAreNoTimeCounters() {
        harness.setLibrary(player1, List.of());
        harness.addToBattlefield(player1, new RegenerationsRestored());

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Regenerations Restored");
    }

    @Test
    @DisplayName("The removal ability checks the time counters as it resolves")
    void counterAbilityChecksCurrentCounterCountWhenItResolves() {
        harness.setLibrary(player1, List.of());
        Permanent source = harness.addToBattlefieldAndReturn(player1, new RegenerationsRestored());
        source.setCounterCount(CounterType.TIME, 2);
        harness.setLife(player1, 20);

        harness.removeCounters(source, CounterType.TIME, 1);
        source.setCounterCount(CounterType.TIME, 3);
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(21);
        harness.assertOnBattlefield(player1, "Regenerations Restored");
        assertThat(gd.extraTurns).isEmpty();
    }
}
