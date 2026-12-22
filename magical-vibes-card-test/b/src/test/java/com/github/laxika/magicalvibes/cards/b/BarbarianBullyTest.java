package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.s.SuntailHawk;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarbarianBully.class, SuntailHawk.class, Unsummon.class})
class BarbarianBullyTest extends BaseCardTest {

    @Test
    void activationDiscardsOneCardAsCost() {
        BarbarianBully discarded = new BarbarianBully();
        activateWithHand(discarded);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);

        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, false);
    }

    @Test
    void allPlayersDeclineAndBullyGetsBoosted() {
        Permanent bully = activateWithHand(new BarbarianBully());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, false);

        assertThat(PermanentGrants.powerBoostOf(gd, bully)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bully)).isEqualTo(2);
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    void firstPlayerToAcceptTakesDamageAndPreventsBoost() {
        Permanent bully = activateWithHand(new BarbarianBully());

        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, true);

        assertThat(PermanentGrants.powerBoostOf(gd, bully)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, bully)).isZero();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 16);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A player is still asked after another accepts, and each accepting player is dealt 4 damage")
    void laterPlayerIsAskedAfterAnAcceptance() {
        Permanent bully = activateWithHand(new BarbarianBully());

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.assertLife(player1, 20);
        harness.handleMayAbilityChosen(player2, true);

        harness.assertLife(player1, 16);
        harness.assertLife(player2, 16);
        assertThat(PermanentGrants.powerBoostOf(gd, bully)).isZero();
    }

    @Test
    void canActivateOnlyOnceEachTurn() {
        activateWithHand(new BarbarianBully());

        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, false);
        harness.setHand(player1, List.of(new BarbarianBully()));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotActivateWithoutCardToDiscard() {
        harness.addToBattlefieldAndReturn(player1, new BarbarianBully());
        harness.setHand(player1, List.of());
        harness.forceActivePlayer(player1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cards to discard at random");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void boostWearsOffAtEndOfTurn() {
        Permanent bully = activateWithHand(new BarbarianBully());

        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, false);
        assertThat(PermanentGrants.powerBoostOf(gd, bully)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bully)).isEqualTo(2);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, bully)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, bully)).isZero();
    }

    @Test
    void canActivateAgainOnLaterTurn() {
        Permanent bully = activateWithHand(new BarbarianBully());

        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, false);

        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.CLEANUP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new BarbarianBully()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, false);

        assertThat(PermanentGrants.powerBoostOf(gd, bully)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bully)).isEqualTo(2);
    }

    @Test
    void activationLimitAppliesBeforeAbilityResolves() {
        harness.addToBattlefieldAndReturn(player1, new BarbarianBully());
        BarbarianBully first = new BarbarianBully();
        SuntailHawk second = new SuntailHawk();
        harness.setHand(player1, List.of(first, second));
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId()).getFirst()).isIn(first, second);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only once each turn");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, false);
    }

    @Test
    void canActivateOnOpponentsTurnAndActivePlayerChoosesFirst() {
        Permanent bully = harness.addToBattlefieldAndReturn(player1, new BarbarianBully());
        harness.setHand(player1, List.of(new SuntailHawk()));
        harness.forceActivePlayer(player2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, false);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 16);
        harness.assertLife(player2, 20);
        assertThat(PermanentGrants.powerBoostOf(gd, bully)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, bully)).isZero();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private Permanent activateWithHand(BarbarianBully cardInHand) {
        Permanent bully = harness.addToBattlefieldAndReturn(player1, new BarbarianBully());
        harness.setHand(player1, List.of(cardInHand));
        harness.forceActivePlayer(player1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        return bully;
    }

    @Test
    void activationDiscardsOneCardAtRandomAsCost() {
        activateWithHandForJudReview(new SuntailHawk());

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Suntail Hawk");

        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, false);
    }

    @Test
    void activePlayerCanAcceptDamage() {
        Permanent bully = activateWithHandForJudReview(new SuntailHawk());

        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player2, false);

        assertThat(PermanentGrants.powerBoostOf(gd, bully)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, bully)).isZero();
        harness.assertLife(player1, 16);
        harness.assertLife(player2, 20);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A player can still have the Bully deal 4 damage to them after it left the battlefield")
    void dealsDamageAfterLeavingTheBattlefield() {
        Permanent bully = harness.addToBattlefieldAndReturn(player1, new BarbarianBully());
        harness.setHand(player1, List.of(new SuntailHawk()));
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, null, null);
        harness.castAndResolveInstant(player2, 0, bully.getId());
        harness.assertInHand(player1, "Barbarian Bully");
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, true);

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 16);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private Permanent activateWithHandForJudReview(SuntailHawk cardInHand) {
        Permanent bully = harness.addToBattlefieldAndReturn(player1, new BarbarianBully());
        harness.setHand(player1, List.of(cardInHand));
        harness.forceActivePlayer(player1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        return bully;
    }
}
