package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AlpineWatchdog;
import com.github.laxika.magicalvibes.cards.d.DoublingSeason;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.t.TraitorousGreed;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BasrisSolidarity.class, AlpineWatchdog.class, GloriousAnthem.class, DoublingSeason.class,
        HardenedScales.class, TraitorousGreed.class})
class BasrisSolidarityTest extends BaseCardTest {

    @Test
    @DisplayName("Puts a +1/+1 counter on each creature you control")
    void putsCounterOnEachCreatureYouControl() {
        Permanent firstBear = harness.addToBattlefieldAndReturn(player1, new AlpineWatchdog());
        Permanent secondBear = harness.addToBattlefieldAndReturn(player1, new AlpineWatchdog());
        Permanent ownNoncreature = harness.addToBattlefieldAndReturn(player1, new GloriousAnthem());
        Permanent opponentBear = harness.addToBattlefieldAndReturn(player2, new AlpineWatchdog());

        harness.setHand(player1, List.of(new BasrisSolidarity()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(firstBear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(secondBear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(ownNoncreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(opponentBear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Resolves with no creatures and leaves opposing creatures unchanged")
    void resolvesWithNoControlledCreatures() {
        Permanent opponent = harness.addToBattlefieldAndReturn(player2, new AlpineWatchdog());
        harness.setHand(player1, List.of(new BasrisSolidarity()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card instanceof BasrisSolidarity);
        assertThat(opponent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Adds to existing counters and affects only creatures present at resolution")
    void usesBattlefieldAtResolutionAndAddsToExistingCounters() {
        Permanent existing = harness.addToBattlefieldAndReturn(player1, new AlpineWatchdog());
        existing.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.setHand(player1, List.of(new BasrisSolidarity()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castSorcery(player1, 0, 0);
        Permanent beforeResolution = harness.addToBattlefieldAndReturn(player1, new AlpineWatchdog());
        harness.passBothPriorities();
        Permanent afterResolution = harness.addToBattlefieldAndReturn(player1, new AlpineWatchdog());

        assertThat(existing.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(beforeResolution.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(afterResolution.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Counts a creature you control but don't own, which keeps the counter when it goes back to its owner")
    void putsCounterOnStolenCreature() {
        Permanent stolen = harness.addToBattlefieldAndReturn(player2, new AlpineWatchdog());
        Permanent stillOpposing = harness.addToBattlefieldAndReturn(player2, new AlpineWatchdog());
        harness.setHand(player1, List.of(new TraitorousGreed(), new BasrisSolidarity()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, stolen.getId());
        harness.handleListChoice(player1, "WHITE");
        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(stolen.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(stillOpposing.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(stolen);
        assertThat(stolen.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The controller orders Hardened Scales and Doubling Season for each creature it puts a counter on")
    void controllerOrdersCounterReplacementsForEachCreature() {
        harness.addToBattlefield(player1, new DoublingSeason());
        harness.addToBattlefield(player1, new HardenedScales());
        Permanent firstBear = harness.addToBattlefieldAndReturn(player1, new AlpineWatchdog());
        Permanent secondBear = harness.addToBattlefieldAndReturn(player1, new AlpineWatchdog());
        harness.setHand(player1, List.of(new BasrisSolidarity()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, 0);
        chooseHardenedScalesFirst();
        chooseHardenedScalesFirst();

        assertThat(firstBear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(secondBear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private void chooseHardenedScalesFirst() {
        PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(order).isNotNull();
        assertThat(order.playerId()).isEqualTo(player1.getId());
        String hardenedScales = order.options().stream()
                .filter(option -> option.contains("Hardened Scales"))
                .findFirst().orElseThrow();
        harness.handleListChoice(player1, hardenedScales);
    }
}
