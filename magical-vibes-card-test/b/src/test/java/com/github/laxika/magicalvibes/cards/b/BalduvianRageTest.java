package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.cards.k.KjeldoranOutrider;
import com.github.laxika.magicalvibes.model.GameData;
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

@CardUsed({BalduvianRage.class, KjeldoranOutrider.class})
class BalduvianRageTest extends BaseCardTest {

    @Test
    @DisplayName("Gives a target attacking creature +X/+0 and schedules a draw")
    void boostsAttackerAndSchedulesDraw() {
        Permanent attacker = addCreatureReady(player2, new KjeldoranOutrider());
        attacker.setAttacking(true);
        castRage(attacker, 3);
        GameData gd = harness.getGameData();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(2);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).hasSize(1);
    }

    @Test
    @DisplayName("The boost wears off at cleanup")
    void boostWearsOffAtCleanup() {
        Permanent attacker = addCreatureReady(player2, new KjeldoranOutrider());
        attacker.setAttacking(true);
        castRage(attacker, 2);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
    }

    @Test
    @DisplayName("The scheduled draw resolves at the next upkeep")
    void drawResolvesAtNextUpkeep() {
        Permanent attacker = addCreatureReady(player2, new KjeldoranOutrider());
        attacker.setAttacking(true);
        castRage(attacker, 1);
        GameData gd = harness.getGameData();

        int handBefore = gd.playerHands.get(player1.getId()).size();
        int deckBefore = gd.playerDecks.get(player1.getId()).size();
        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckBefore - 1);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    @DisplayName("Cannot target a non-attacking creature")
    void cannotTargetNonAttackingCreature() {
        Permanent creature = addCreatureReady(player2, new KjeldoranOutrider());
        prepareRage(1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, 1, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Allows X to be zero")
    void allowsZeroX() {
        Permanent attacker = addCreatureReady(player2, new KjeldoranOutrider());
        attacker.setAttacking(true);
        castRage(attacker, 0);

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(2);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).hasSize(1);
    }

    @Test
    @DisplayName("Does not resolve if the target stops attacking")
    void doesNotResolveIfTargetStopsAttacking() {
        Permanent attacker = addCreatureReady(player2, new KjeldoranOutrider());
        attacker.setAttacking(true);
        prepareRage(1);

        harness.castInstant(player1, 0, 1, attacker.getId());
        attacker.setAttacking(false);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    @DisplayName("Can boost an attacking creature you control")
    void boostsOwnAttacker() {
        Permanent attacker = addCreatureReady(player1, new KjeldoranOutrider());
        attacker.setAttacking(true);
        castRage(attacker, 4);

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(2);
    }

    @Test
    @DisplayName("The delayed draw survives the attacker leaving and happens only once")
    void delayedDrawSurvivesAttackerLeaving() {
        Permanent attacker = addCreatureReady(player2, new KjeldoranOutrider());
        attacker.setAttacking(true);
        castRage(attacker, 2);
        int handBefore = gd.playerHands.get(player1.getId()).size();
        int opponentHandBefore = gd.playerHands.get(player2.getId()).size();
        gd.playerBattlefields.get(player2.getId()).remove(attacker);
        gd.playerGraveyards.get(player2.getId()).add(attacker.getCard());

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(opponentHandBefore);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Cast during an opponent's turn, the draw uses the stack at the caster's own upkeep")
    void castOnOpponentsTurnDrawsAtOwnUpkeep() {
        harness.forceActivePlayer(player2);
        Permanent attacker = addCreatureReady(player2, new KjeldoranOutrider());
        attacker.setAttacking(true);
        castRage(attacker, 1);
        int handBefore = gd.playerHands.get(player1.getId()).size();

        advanceToUpkeep(player1);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);

        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Two copies on the same attacker add their boosts and each draws a card")
    void twoCopiesStackAndEachDraws() {
        Permanent attacker = addCreatureReady(player2, new KjeldoranOutrider());
        attacker.setAttacking(true);
        castRage(attacker, 1);
        castRage(attacker, 3);

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(2);

        int handBefore = gd.playerHands.get(player1.getId()).size();
        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 2);
    }

    private void prepareRage(int xValue) {
        harness.setHand(player1, List.of(new BalduvianRage()));
        harness.addMana(player1, ManaColor.RED, 1);
        if (xValue > 0) {
            harness.addMana(player1, ManaColor.COLORLESS, xValue);
        }
    }

    private void castRage(Permanent target, int xValue) {
        prepareRage(xValue);
        harness.castInstant(player1, 0, xValue, target.getId());
        harness.passBothPriorities();
    }
}
