package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.m.MoonsilverKey;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.model.effect.ControlledCreaturesEnterWithAdditionalCountersThisTurnEffect;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ZameckGuildmage.class, GrizzlyBears.class})
class ZameckGuildmageTest extends BaseCardTest {

    @Test
    @DisplayName("After activating, a creature entering under your control gets an additional +1/+1 counter")
    void creatureEntersWithAdditionalCounter() {
        addReadyGuildmage(player1);
        activateCounterAbility();

        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Without activating, entering creatures get no counter")
    void noCounterWithoutActivation() {
        addReadyGuildmage(player1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Activating twice stacks the additional counters")
    void twoActivationsStack() {
        addReadyGuildmage(player1);
        activateCounterAbility();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Opponent's creatures do not get the additional counter")
    void opponentCreaturesUnaffected() {
        addReadyGuildmage(player1);
        activateCounterAbility();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        Permanent bears = findPermanent(player2, "Grizzly Bears");
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The additional-counter effect wears off at end of turn")
    void effectWearsOffAtEndOfTurn() {
        addReadyGuildmage(player1);
        activateCounterAbility();

        assertThat(gd.floatingEffectsOnPlayer(player1.getId(),
                ControlledCreaturesEnterWithAdditionalCountersThisTurnEffect.class)).hasSize(1);

        gd.rulesEvents.occur(new TurnEvent.Cleanup(gd.activePlayerId));

        assertThat(gd.floatingEffectsOnPlayer(player1.getId(),
                ControlledCreaturesEnterWithAdditionalCountersThisTurnEffect.class)).isEmpty();
    }

    @Test
    @DisplayName("Second ability removes a +1/+1 counter from a creature you control and draws a card")
    void drawAbilityRemovesCounterAndDraws() {
        Permanent guildmage = addReadyGuildmage(player1);
        guildmage.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        int handBefore = gd.playerHands.get(player1.getId()).size();

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(guildmage.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Second ability cannot be activated when no creature has a +1/+1 counter")
    void drawAbilityRequiresCounter() {
        addReadyGuildmage(player1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("counter");
    }

    @Test
    void counterEffectAppliesToEveryEntryAfterSourceLeaves() {
        Permanent source = addReadyGuildmage(player1);
        activateCounterAbility();
        assertThat(source.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        gd.playerBattlefields.get(player1.getId()).remove(source);
        gd.playerGraveyards.get(player1.getId()).add(source.getCard());

        Permanent first = harness.enterBattlefieldAndReturn(player1, new ZameckGuildmage());
        Permanent second = harness.enterBattlefieldAndReturn(player1, new ZameckGuildmage());

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    void counterEffectDoesNotApplyBeforeAbilityResolves() {
        addReadyGuildmage(player1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, 0, null, null);

        Permanent before = harness.enterBattlefieldAndReturn(player1, new ZameckGuildmage());
        assertThat(before.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.passBothPriorities();
        Permanent after = harness.enterBattlefieldAndReturn(player1, new ZameckGuildmage());
        assertThat(after.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(before.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    void drawCostCanUseAnotherCreatureAndIsPaidBeforeResolution() {
        harness.addToBattlefield(player1, new ZameckGuildmage());
        Permanent donor = harness.addToBattlefieldAndReturn(player1, new ZameckGuildmage());
        donor.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new ZameckGuildmage()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(donor.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    void playerChoosesWhichControlledCreaturePaysCounterCost() {
        Permanent source = addReadyGuildmage(player1);
        Permanent donor = harness.addToBattlefieldAndReturn(player1, new ZameckGuildmage());
        source.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        donor.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new ZameckGuildmage()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.handlePermanentChosen(player1, donor.getId());

        assertThat(source.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(donor.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    void opponentCounterCannotPayDrawCost() {
        addReadyGuildmage(player1);
        Permanent opponentCreature = addReadyGuildmage(player2);
        opponentCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("counter");
        assertThat(opponentCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private Permanent addReadyGuildmage(Player player) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new ZameckGuildmage());
        perm.setSummoningSick(false);
        return perm;
    }

    private void activateCounterAbility() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
    }

    @Test
    @CardUsed({ZameckGuildmage.class, MarchOfTheMachines.class, MoonsilverKey.class})
    @DisplayName("An artifact that enters as a creature because of March of the Machines gets the additional counter")
    void artifactEnteringAsCreatureGetsCounter() {
        addReadyGuildmage(player1);
        harness.addToBattlefield(player1, new MarchOfTheMachines());
        activateCounterAbility();

        Permanent key = harness.enterBattlefieldAndReturn(player1, new MoonsilverKey());

        assertThat(gqs.isCreature(gd, key)).isTrue();
        assertThat(key.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }
}
