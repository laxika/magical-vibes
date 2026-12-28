package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TouchOfVitae.class, BalduvianBears.class, Forest.class})
class TouchOfVitaeTest extends BaseCardTest {

    private Permanent castOnOwnCreature() {
        Permanent creature = addCreatureReady(player1, new BalduvianBears());

        harness.setHand(player1, List.of(new TouchOfVitae()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castAndResolveInstant(player1, 0, creature.getId());
        return creature;
    }

    @Test
    @DisplayName("Target creature gains haste until end of turn")
    void grantsHaste() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new BalduvianBears());
        harness.setHand(player1, List.of(new TouchOfVitae()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castAndResolveInstant(player1, 0, creature.getId());

        assertThat(gqs.hasKeyword(gd, creature, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Haste lets a summoning-sick creature attack this turn")
    void hasteAllowsSummoningSickCreatureToAttack() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new BalduvianBears());
        harness.setHand(player1, List.of(new TouchOfVitae()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castAndResolveInstant(player1, 0, creature.getId());
        declareAttackers(List.of(0));

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), creature.getId())).isTrue();
    }

    @Test
    @DisplayName("Granted {0} ability untaps the creature")
    void grantedAbilityUntaps() {
        Permanent creature = castOnOwnCreature();
        creature.tap();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(creature.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Granted ability can be activated only once")
    void grantedAbilityOnlyOnce() {
        Permanent creature = castOnOwnCreature();
        creature.tap();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        creature.tap();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(creature.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Granted ability wears off at end of turn")
    void grantedAbilityWearsOff() {
        Permanent creature = castOnOwnCreature();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        creature.tap();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Schedules a card draw at the beginning of the next turn's upkeep")
    void schedulesDrawAtNextUpkeep() {
        castOnOwnCreature();

        List<TemporaryGlobalTriggeredAbility> scheduled = WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP);
        assertThat(scheduled).hasSize(1);
        assertThat(scheduled.getFirst().controllerId()).isEqualTo(player1.getId());

        int handBefore = gd.playerHands.get(player1.getId()).size();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.UPKEEP);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
        harness.withAutoStop(TurnStep.UPKEEP, harness::passBothPriorities);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    @DisplayName("An opponent's creature can receive and activate the granted ability")
    void targetsOpponentCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        creature.tap();
        harness.setHand(player1, List.of(new TouchOfVitae()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castAndResolveInstant(player1, 0, creature.getId());
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        assertThat(creature.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNoncreature() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(new TouchOfVitae()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A later casting grants a fresh once-only untap ability")
    void laterCastingGrantsFreshAbility() {
        Permanent creature = castOnOwnCreature();
        creature.tap();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new TouchOfVitae()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castAndResolveInstant(player1, 0, creature.getId());
        creature.tap();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(creature.isTapped()).isFalse();
        creature.tap();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("An illegal target prevents the delayed draw from being scheduled")
    void illegalTargetPreventsDelayedDraw() {
        Permanent creature = addCreatureReady(player1, new BalduvianBears());
        harness.setHand(player1, List.of(new TouchOfVitae()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castInstant(player1, 0, creature.getId());
        gd.playerBattlefields.get(player1.getId()).remove(creature);

        harness.passBothPriorities();

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
        harness.assertInGraveyard(player1, "Touch of Vitae");
    }

    @Test
    @DisplayName("Casting during upkeep waits until next turn's upkeep")
    void castingDuringUpkeepWaitsForNextTurn() {
        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.UPKEEP);
        castOnOwnCreature();
        int handBefore = gd.playerHands.get(player1.getId()).size();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).hasSize(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.UPKEEP);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
        harness.withAutoStop(TurnStep.UPKEEP, harness::passBothPriorities);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }
}
