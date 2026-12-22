package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LeylineOfPunishment;
import com.github.laxika.magicalvibes.cards.p.PlatinumAngel;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SovereignsBite;
import com.github.laxika.magicalvibes.cards.v.VizkopaVampire;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AngelOfGrace.class, Shock.class, PlatinumAngel.class, VizkopaVampire.class, SovereignsBite.class,
        LeylineOfPunishment.class})
class AngelOfGraceTest extends BaseCardTest {

    @Test
    @DisplayName("Its enters-the-battlefield ability keeps its controller at 1 life for the turn")
    void damageCannotReduceControllerBelowOneForTheTurn() {
        harness.setLife(player1, 2);
        castAngelOfGrace();

        shockPlayer1();

        assertThat(gd.getLife(player1.getId())).isEqualTo(1);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("The life floor expires at cleanup")
    void lifeFloorExpiresAtCleanup() {
        harness.setLife(player1, 2);
        castAngelOfGrace();

        harness.forceStep(TurnStep.CLEANUP);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        harness.setLife(player1, 2);
        shockPlayer1();

        assertThat(gd.getLife(player1.getId())).isEqualTo(0);
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Its graveyard ability exiles it and sets its controller's life total to 10")
    void graveyardAbilitySetsLifeToTen() {
        AngelOfGrace angel = new AngelOfGrace();
        harness.setGraveyard(player1, List.of(angel));
        harness.setLife(player1, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateGraveyardAbility(player1, 0);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getLife(player1.getId())).isEqualTo(3);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(10);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Further damage at 1 life keeps its controller at 1 life")
    void repeatedDamageAtOneLifeStillDealsDamage() {
        harness.setLife(player1, 2);
        castAngelOfGrace();

        shockPlayer1();
        shockPlayer1();

        assertThat(gd.getLife(player1.getId())).isEqualTo(1);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("An opponent can still be reduced to 0 life by damage")
    void protectionDoesNotApplyToOpponent() {
        castAngelOfGrace();
        harness.setLife(player2, 2);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.getLife(player2.getId())).isZero();
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("The life floor lasts for the turn even after Angel of Grace dies")
    void protectionPersistsAfterAngelDies() {
        harness.setLife(player1, 2);
        castAngelOfGrace();
        var angelId = findPermanent(player1, "Angel of Grace").getId();
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveInstant(player1, 0, angelId);
        harness.castAndResolveInstant(player1, 0, angelId);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();

        shockPlayer1();

        assertThat(gd.getLife(player1.getId())).isEqualTo(1);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Damage at 0 life reduces the life total further instead of raising it to 1")
    void damageAtZeroLifeDoesNotRaiseLifeToOne() {
        harness.addToBattlefield(player1, new PlatinumAngel());
        castAngelOfGrace();
        harness.setLife(player1, 0);

        shockPlayer1();

        assertThat(gd.getLife(player1.getId())).isEqualTo(-2);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Damage at a negative life total reduces it further")
    void damageAtNegativeLifeContinuesReducingLife() {
        harness.addToBattlefield(player1, new PlatinumAngel());
        castAngelOfGrace();
        harness.setLife(player1, -3);

        shockPlayer1();

        assertThat(gd.getLife(player1.getId())).isEqualTo(-5);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("The graveyard ability can be activated on an opponent's turn and lowers a higher life total to 10")
    void graveyardAbilityCanReduceLifeAndActivateOnOpponentsTurn() {
        harness.setGraveyard(player1, List.of(new AngelOfGrace()));
        harness.setLife(player1, 20);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateGraveyardAbility(player1, 0);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(10);
    }

    @Test
    @DisplayName("Cast in response to lethal damage, it saves its controller only because its ability resolves first")
    void castWithFlashInResponseToLethalDamage() {
        harness.setLife(player1, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, player1.getId());
        harness.passPriority(player2);

        harness.setHand(player1, List.of(new AngelOfGrace()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 1);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Combat damage is still dealt in full, so an attacker with lifelink gains its controller the full amount")
    void lifelinkGainsFullDamageDespiteLifeFloor() {
        harness.setLife(player1, 2);
        castAngelOfGrace();
        harness.setLife(player2, 20);
        addCreatureReady(player2, new VizkopaVampire()).setAttacking(true);

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of());
        resolveCombat(player2);

        harness.assertLife(player1, 1);
        harness.assertLife(player2, 23);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
    }

    @Test
    @DisplayName("Loss of life that isn't damage can still take its controller below 1 life")
    void lifeLossIsNotLimited() {
        harness.setLife(player1, 2);
        castAngelOfGrace();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new SovereignsBite()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player2, 0, player1.getId());

        harness.assertLife(player1, -1);
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("The graveyard ability can't raise the life total of a player who can't gain life")
    void graveyardAbilityCannotRaiseLifeWhenLifeGainIsForbidden() {
        harness.addToBattlefield(player2, new LeylineOfPunishment());
        activateFromGraveyardAtLife(3);

        harness.assertLife(player1, 3);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The graveyard ability still lowers the life total of a player who can't gain life")
    void graveyardAbilityLowersLifeWhenLifeGainIsForbidden() {
        harness.addToBattlefield(player2, new LeylineOfPunishment());
        activateFromGraveyardAtLife(15);

        harness.assertLife(player1, 10);
    }

    private void activateFromGraveyardAtLife(int life) {
        harness.setGraveyard(player1, List.of(new AngelOfGrace()));
        harness.setLife(player1, life);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
    }

    private void castAngelOfGrace() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new AngelOfGrace()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private void shockPlayer1() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, player1.getId());
    }
}
