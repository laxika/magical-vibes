package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.r.ReturnTheFavor;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.s.Spellbook;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BrotherhoodScribe.class, GrizzlyBears.class, LeoninScimitar.class, Spellbook.class,
        ReturnTheFavor.class})
class BrotherhoodScribeTest extends BaseCardTest {

    @Test
    void cannotActivateWithoutThreeArtifacts() {
        Permanent scribe = addReadyScribe();
        harness.addToBattlefield(player1, new Spellbook());
        harness.addToBattlefield(player1, new LeoninScimitar());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Metalcraft");
        assertThat(scribe.isTapped()).isFalse();
    }

    @Test
    void gainsEnergyAndBoostsAllOwnCreaturesUntilEndOfTurn() {
        Permanent scribe = addReadyScribe();
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        addArtifacts();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, scribe)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, scribe)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(3);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, scribe)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, scribe)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    void doesNotBoostWhenEnergyIsGainedDuringAnOpponentsTurn() {
        Permanent scribe = addReadyScribe();
        addArtifacts();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passPriority(player2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, scribe)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, scribe)).isEqualTo(3);
    }

    @Test
    void doesNotTriggerWhenEnergyIsGainedDuringAnOpponentsTurn() {
        addReadyScribe();
        addArtifacts();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passPriority(player2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void opponentsArtifactsDoNotEnableMetalcraft() {
        addReadyScribe();
        harness.addToBattlefield(player1, new Spellbook());
        harness.addToBattlefield(player1, new Spellbook());
        harness.addToBattlefield(player2, new Spellbook());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Metalcraft");
    }

    @Test
    void losingMetalcraftAfterActivationDoesNotStopEnergyGain() {
        Permanent scribe = addReadyScribe();
        addArtifacts();
        harness.activateAbility(player1, 0, null, null);
        gd.playerBattlefields.get(player1.getId()).remove(1);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, scribe)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, scribe)).isEqualTo(4);
    }

    @Test
    void boostIncludesCreaturesPresentAtResolutionButNotLaterArrivalsOrOpponents() {
        addReadyScribe();
        addArtifacts();
        Permanent opponent = addCreatureReady(player2, new GrizzlyBears());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        Permanent beforeResolution = addCreatureReady(player1, new GrizzlyBears());
        resolveAllTriggers();
        Permanent afterResolution = addCreatureReady(player1, new GrizzlyBears());

        assertThat(gqs.getEffectivePower(gd, beforeResolution)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, beforeResolution)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, afterResolution)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, afterResolution)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, opponent)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opponent)).isEqualTo(2);
    }

    private Permanent addReadyScribe() {
        return addCreatureReady(player1, new BrotherhoodScribe());
    }

    private void addArtifacts() {
        harness.addToBattlefield(player1, new Spellbook());
        harness.addToBattlefield(player1, new LeoninScimitar());
        harness.addToBattlefield(player1, new Spellbook());
    }

    @Test
    @DisplayName("An opponent's copy of the energy trigger boosts that opponent's creatures, though it isn't their turn")
    void opponentsCopyBoostsTheirCreatures() {
        Permanent scribe = addReadyScribe();
        addArtifacts();
        Permanent opposingBears = addCreatureReady(player2, new GrizzlyBears());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        copyTopAbilityAndResolveCopy();

        assertThat(gqs.getEffectivePower(gd, opposingBears)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, scribe)).isEqualTo(1);
        resolveAllTriggers();
        assertThat(gqs.getEffectivePower(gd, scribe)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, opposingBears)).isEqualTo(3);
    }

    /** The opponent copies the ability on top of the stack, and the copy resolves; the original is still on the stack. */
    private void copyTopAbilityAndResolveCopy() {
        harness.setHand(player2, List.of(new ReturnTheFavor()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castModalInstantWithModes(player2, 0, 1, 2, new int[]{0},
                List.of(gd.stack.getLast().getTargetableId()));
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
    }
}
