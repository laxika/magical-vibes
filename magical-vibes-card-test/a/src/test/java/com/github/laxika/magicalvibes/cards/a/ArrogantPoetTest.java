package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CourageousResolve;
import com.github.laxika.magicalvibes.cards.l.LashOfMalice;
import com.github.laxika.magicalvibes.cards.s.SpinedKarok;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArrogantPoet.class, CourageousResolve.class, LashOfMalice.class, SpinedKarok.class})
class ArrogantPoetTest extends BaseCardTest {

    @Test
    @DisplayName("A controller who can't lose life (Courageous Resolve) can't pay the life and isn't asked (CR 119.8)")
    void controllerWhoCantLoseLifeIsNotAsked() {
        Permanent poet = addCreatureReady(player1, new ArrogantPoet());
        harness.setLife(player1, 5);
        harness.setHand(player1, List.of(new CourageousResolve()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castInstant(player1, 0);
        harness.passBothPriorities();
        assertThat(gqs.canPlayerLoseLife(gd, player1.getId())).isFalse();

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.getLife(player1.getId())).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, poet, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Once it gains flying, a creature without flying or reach can't block it")
    void groundCreatureCantBlockPoetAfterPayment() {
        Permanent poet = addCreatureReady(player1, new ArrogantPoet());
        Permanent karok = addCreatureReady(player2, new SpinedKarok());

        declareAttackers(List.of(0));
        resolveAllTriggers();
        assertThat(bls.canBlockAttacker(gd, karok, poet, gd.playerBattlefields.get(player2.getId()))).isTrue();
        harness.withAutoStop(gd.currentStep, () -> harness.handleMayAbilityChosen(player1, true));

        assertThat(bls.canBlockAttacker(gd, karok, poet, gd.playerBattlefields.get(player2.getId()))).isFalse();
    }

    @Test
    @DisplayName("Its controller may still pay 2 life after the Poet dies in response to the trigger")
    void mayStillPayAfterPoetDiesInResponse() {
        Permanent poet = addCreatureReady(player1, new ArrogantPoet());
        addCreatureReady(player2, new SpinedKarok());
        harness.setHand(player1, List.of(new LashOfMalice()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        int lifeBefore = gd.getLife(player1.getId());

        declareAttackers(List.of(0));
        harness.castInstant(player1, 0, poet.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Arrogant Poet");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, lifeBefore - 2);
        harness.assertInGraveyard(player1, "Arrogant Poet");
    }

    @Test
    @DisplayName("A controller with exactly 2 life may pay it and then loses the game")
    void mayPayLastTwoLife() {
        addCreatureReady(player1, new ArrogantPoet());
        harness.setLife(player1, 2);

        declareAttackers(List.of(0));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 0);
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Paying 2 life when it attacks gives it flying")
    void mayPayLifeToGainFlying() {
        Permanent poet = addCreatureReady(player1, new ArrogantPoet());
        int lifeBefore = gd.getLife(player1.getId());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore - 2);
        assertThat(gqs.hasKeyword(gd, poet, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Declining the payment costs no life and gives no flying")
    void decliningLifePaymentDoesNothing() {
        Permanent poet = addCreatureReady(player1, new ArrogantPoet());
        int lifeBefore = gd.getLife(player1.getId());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore);
        assertThat(gqs.hasKeyword(gd, poet, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("The flying it gained ends at end of turn")
    void flyingWearsOffAtEndOfTurn() {
        Permanent poet = addCreatureReady(player1, new ArrogantPoet());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gqs.hasKeyword(gd, poet, Keyword.FLYING)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, poet, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("A controller with 1 life can't pay 2 life and isn't asked")
    void cannotPayTwoLifeWithOnlyOneLife() {
        Permanent poet = addCreatureReady(player1, new ArrogantPoet());
        harness.setLife(player1, 1);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        harness.assertLife(player1, 1);
        assertThat(gqs.hasKeyword(gd, poet, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Only the attacking Poet gains flying, not another one that stayed home")
    void onlyAttackingPoetGainsFlying() {
        Permanent idlePoet = addCreatureReady(player1, new ArrogantPoet());
        Permanent attackingPoet = addCreatureReady(player1, new ArrogantPoet());
        int lifeBefore = gd.getLife(player1.getId());

        declareAttackers(List.of(1));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, lifeBefore - 2);
        assertThat(gqs.hasKeyword(gd, attackingPoet, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, idlePoet, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("The attacking Poet's controller pays, and the defending player's Poet doesn't trigger")
    void defendingPlayersPoetDoesNotTriggerAndAttackingControllerPays() {
        Permanent defendingPoet = addCreatureReady(player1, new ArrogantPoet());
        Permanent attackingPoet = addCreatureReady(player2, new ArrogantPoet());
        int defendingLifeBefore = gd.getLife(player1.getId());
        int attackingLifeBefore = gd.getLife(player2.getId());

        declareAttackers(player2, List.of(0));
        harness.passBothPriorities();
        harness.withAutoStop(gd.currentStep, () -> harness.handleMayAbilityChosen(player2, true));

        harness.assertLife(player2, attackingLifeBefore - 2);
        harness.assertLife(player1, defendingLifeBefore);
        assertThat(gqs.hasKeyword(gd, attackingPoet, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, defendingPoet, Keyword.FLYING)).isFalse();
    }
}
