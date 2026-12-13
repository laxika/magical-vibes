package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.t.TsaboTavoc;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HallOfEchoes.class, GrizzlyBears.class, TsaboTavoc.class})
class HallOfEchoesTest extends BaseCardTest {

    @Test
    @DisplayName("Becomes a copy of target creature you control until end of turn")
    void becomesCopyUntilEndOfTurn() {
        Permanent hall = harness.addToBattlefieldAndReturn(player1, new HallOfEchoes());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, 0, 1, null, bears.getId());
        harness.passBothPriorities();

        assertThat(hall.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(gqs.isCreature(gd, hall)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(hall.getCard()).isSameAs(hall.getOriginalCard());
        assertThat(gqs.isCreature(gd, hall)).isFalse();
    }

    @Test
    @DisplayName("Copying a legendary creature keeps both, as the legend rule doesn't apply this turn")
    void legendRuleDoesNotApplyThisTurn() {
        Permanent hall = harness.addToBattlefieldAndReturn(player1, new HallOfEchoes());
        Permanent tsabo = harness.addToBattlefieldAndReturn(player1, new TsaboTavoc());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, 0, 1, null, tsabo.getId());
        harness.passBothPriorities();
        harness.runStateBasedActions();

        assertThat(hall.getCard().getName()).isEqualTo("Tsabo Tavoc");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(hall, tsabo);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The legend-rule exemption covers other permanents you control this turn")
    void exemptionCoversOtherPermanentsThisTurn() {
        harness.addToBattlefield(player1, new HallOfEchoes());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, 0, 1, null, bears.getId());
        harness.passBothPriorities();

        Permanent first = harness.addToBattlefieldAndReturn(player1, new TsaboTavoc());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new TsaboTavoc());
        harness.runStateBasedActions();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(first, second);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The legend-rule exemption doesn't protect an opponent's permanents")
    void exemptionDoesNotCoverOpponent() {
        harness.addToBattlefield(player1, new HallOfEchoes());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, 0, 1, null, bears.getId());
        harness.passBothPriorities();

        Permanent first = harness.addToBattlefieldAndReturn(player2, new TsaboTavoc());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new TsaboTavoc());
        harness.runStateBasedActions();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).containsExactly(first.getId(), second.getId());
    }

    @Test
    @DisplayName("The legend rule applies again after the turn ends")
    void exemptionEndsAtEndOfTurn() {
        harness.addToBattlefield(player1, new HallOfEchoes());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, 0, 1, null, bears.getId());
        harness.passBothPriorities();
        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player2, TurnStep.UPKEEP);

        Permanent first = harness.addToBattlefieldAndReturn(player1, new TsaboTavoc());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new TsaboTavoc());
        harness.runStateBasedActions();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).containsExactly(first.getId(), second.getId());
    }

    @Test
    @DisplayName("Cannot target a creature an opponent controls")
    void cannotTargetOpponentsCreature() {
        harness.addToBattlefield(player1, new HallOfEchoes());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }
}
