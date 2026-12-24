package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.StormChargedSlasher;
import com.github.laxika.magicalvibes.model.DayNight;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LastTurnFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({RecklessStormseeker.class, StormChargedSlasher.class, GrizzlyBears.class})
class RecklessStormseekerTest extends BaseCardTest {

    @Test
    @DisplayName("Front face boosts a creature you control and grants haste at beginning of combat")
    void frontFaceBoostsAndGrantsHaste() {
        gd.dayNight = DayNight.DAY;
        harness.enterBattlefieldAndReturn(player1, new RecklessStormseeker());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        advanceToCombat(player1);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Back face boosts a creature you control and grants trample and haste at beginning of combat")
    void backFaceBoostsAndGrantsTrampleAndHaste() {
        gd.dayNight = DayNight.NIGHT;
        Permanent source = harness.enterBattlefieldAndReturn(player1, new RecklessStormseeker());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(source.isTransformed()).isTrue();
        advanceToCombat(player1);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("The trigger cannot target a creature controlled by an opponent")
    void cannotTargetOpponentCreature() {
        gd.dayNight = DayNight.DAY;
        harness.enterBattlefieldAndReturn(player1, new RecklessStormseeker());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        advanceToCombat(player1);

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, opponentCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The boost and haste wear off at end of turn")
    void frontFaceEffectsWearOffAtEndOfTurn() {
        gd.dayNight = DayNight.DAY;
        harness.enterBattlefieldAndReturn(player1, new RecklessStormseeker());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        advanceToCombat(player1);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();

        gd.interaction.clearAwaitingInput();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isFalse();
    }

    @Test
    void frontFaceCanTargetItself() {
        Permanent source = harness.enterBattlefieldAndReturn(player1, new RecklessStormseeker());

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
        advanceToCombat(player1);
        harness.handlePermanentChosen(player1, source.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, source)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, source, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, source, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    void backFaceCanTargetItselfAndEffectsExpire() {
        gd.dayNight = DayNight.NIGHT;
        Permanent source = harness.enterBattlefieldAndReturn(player1, new RecklessStormseeker());

        advanceToCombat(player1);
        harness.handlePermanentChosen(player1, source.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, source)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, source, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, source, Keyword.HASTE)).isTrue();

        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);

        assertThat(gqs.getEffectivePower(gd, source)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, source, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, source, Keyword.HASTE)).isFalse();
    }

    @Test
    void neitherFaceTriggersDuringOpponentsCombat() {
        for (DayNight designation : new DayNight[]{DayNight.DAY, DayNight.NIGHT}) {
            gd.dayNight = designation;
            Permanent source = harness.enterBattlefieldAndReturn(player1, new RecklessStormseeker());

            advanceToCombat(player2);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gqs.hasKeyword(gd, source, Keyword.HASTE)).isFalse();
            gd.playerBattlefields.get(player1.getId()).clear();
        }
    }

    @Test
    void dayAndNightTransformBothFacesAtUntap() {
        Permanent source = harness.enterBattlefieldAndReturn(player1, new RecklessStormseeker());
        gd.previousTurnActivePlayerId = player1.getId();
        LastTurnFixtures.spellsCast(gd, player1.getId(), 0);

        harness.performUntapStep(player2);

        assertThat(gd.dayNight).isEqualTo(DayNight.NIGHT);
        assertThat(source.isTransformed()).isTrue();

        gd.previousTurnActivePlayerId = player2.getId();
        LastTurnFixtures.spellsCast(gd, player2.getId(), 2);
        harness.performUntapStep(player1);

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
        assertThat(source.isTransformed()).isFalse();
        advanceToCombat(player1);
        harness.handlePermanentChosen(player1, source.getId());
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, source)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, source, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, source, Keyword.TRAMPLE)).isFalse();
    }

    private void advanceToCombat(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.BEGINNING_OF_COMBAT);
    }
}
