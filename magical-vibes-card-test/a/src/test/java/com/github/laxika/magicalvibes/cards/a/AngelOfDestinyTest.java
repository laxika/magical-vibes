package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.i.IntoTheRoil;
import com.github.laxika.magicalvibes.cards.m.MaraudingBlightPriest;
import com.github.laxika.magicalvibes.cards.p.PlatinumAngel;
import com.github.laxika.magicalvibes.cards.r.ReflectDamage;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AngelOfDestiny.class, IntoTheRoil.class, MaraudingBlightPriest.class, PlatinumAngel.class,
        ReflectDamage.class})
class AngelOfDestinyTest extends BaseCardTest {

    @Test
    @DisplayName("Combat damage makes both the controller and damaged player gain that much life")
    void combatDamageMakesBothPlayersGainThatMuchLife() {
        addCreatureReady(player1, new AngelOfDestiny());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(24);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("At the end step, a player attacked by Angel of Destiny loses when life is high enough")
    void attackedPlayerLosesAtEndStepWhenLifeThresholdIsMet() {
        addCreatureReady(player1, new AngelOfDestiny());
        harness.setLife(player1, 35);

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("The end-step loss does not trigger below the life threshold")
    void endStepLossDoesNotTriggerBelowLifeThreshold() {
        addCreatureReady(player1, new AngelOfDestiny());
        harness.setLife(player1, 30);

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("The end-step loss is prevented by Platinum Angel")
    void cantLoseEffectPreventsEndStepLoss() {
        addCreatureReady(player1, new AngelOfDestiny());
        addCreatureReady(player2, new PlatinumAngel());
        harness.setLife(player1, 35);

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of());
        resolveCombat();
        resolveAllTriggers();

        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Each Angel of Destiny triggers when another creature you control deals combat damage")
    void anotherCreatureTriggersEachAngelsLifeGain() {
        addCreatureReady(player1, new AngelOfDestiny());
        addCreatureReady(player1, new AngelOfDestiny());

        declareAttackers(List.of(1));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(28);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(24);
    }

    @Test
    @DisplayName("A player attacked by a blocked Angel of Destiny still loses at the end step")
    void blockedAngelStillCausesAttackedPlayerToLose() {
        addCreatureReady(player1, new AngelOfDestiny());
        addCreatureReady(player2, new AngelOfDestiny());
        harness.setLife(player1, 35);

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(35);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);

        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("No player loses at the end step if Angel of Destiny didn't attack")
    void nonattackingAngelDoesNotCausePlayerToLose() {
        addCreatureReady(player1, new AngelOfDestiny());
        harness.setLife(player1, 35);

        declareAttackers(List.of());
        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("The life threshold is checked again as the end-step ability resolves")
    void lifeThresholdIsRecheckedWhenEndStepAbilityResolves() {
        addCreatureReady(player1, new AngelOfDestiny());
        harness.setLife(player1, 35);

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        harness.withAutoStop(TurnStep.END_STEP, () -> harness.passUntil(TurnStep.END_STEP));
        assertThat(gd.stack).isNotEmpty();
        harness.setLife(player1, 34);
        resolveAllTriggers();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Reaching the life threshold after the end step began doesn't trigger the loss")
    void gainingLifeAfterEndStepBeginsDoesNotCreateLossTrigger() {
        addCreatureReady(player1, new AngelOfDestiny());
        harness.setLife(player1, 30);

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        harness.withAutoStop(TurnStep.END_STEP, () -> harness.passUntil(TurnStep.END_STEP));
        assertThat(gd.stack).isEmpty();
        harness.setLife(player1, 35);
        resolveAllTriggers();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("In Commander the life threshold is 15 above a starting life total of 40")
    void commanderRequiresFifteenLifeAboveForty() {
        gd.format = DeckFormat.COMMANDER;
        addCreatureReady(player1, new AngelOfDestiny());
        harness.setLife(player1, 40);
        harness.setLife(player2, 40);

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();
        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("The attacked player doesn't lose if Angel of Destiny left the battlefield before the end step")
    void endStepLossDoesNotTriggerAfterAngelLeaves() {
        Permanent angel = addCreatureReady(player1, new AngelOfDestiny());
        harness.setLife(player1, 50);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));
        returnToHand(angel);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(angel);

        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("The attacked player still loses if Angel of Destiny leaves with its end-step ability on the stack")
    void endStepLossResolvesAfterAngelLeavesInResponse() {
        Permanent angel = addCreatureReady(player1, new AngelOfDestiny());
        harness.setLife(player1, 35);

        declareAttackers(List.of(0));
        resolveCombat();
        resolveAllTriggers();

        harness.withAutoStop(TurnStep.END_STEP, () -> {
            harness.passUntil(TurnStep.END_STEP);
            assertThat(gd.stack).isNotEmpty();
            returnToHand(angel);
        });
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(angel);
        resolveAllTriggers();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Combat damage redirected to its controller gains that player twice that much life as one event")
    void damageRedirectedToControllerGainsTwiceTheLifeAsOneEvent() {
        addCreatureReady(player1, new AngelOfDestiny());
        Permanent priest = addCreatureReady(player1, new MaraudingBlightPriest());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.castFromHand(player1, new ReflectDamage(), "{3}{R}{W}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, priest.getId());

        declareAttackers(List.of(1));
        resolveCombat();
        resolveAllTriggers();

        harness.assertLife(player1, 23);
        harness.assertLife(player2, 19);
    }

    private void returnToHand(Permanent permanent) {
        harness.setHand(player2, List.of(new IntoTheRoil()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castInstant(player2, 0, permanent.getId());
        harness.passBothPriorities();
    }
}
