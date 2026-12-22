package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LeylineOfSanctity;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LifeHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AstarionTheDecadent.class, LeylineOfSanctity.class, LightningBolt.class})
class AstarionTheDecadentTest extends BaseCardTest {

    private static final String FEED =
            "Feed — Target opponent loses life equal to the amount of life they lost this turn.";
    private static final String FRIENDS =
            "Friends — You gain life equal to the amount of life you gained this turn.";

    @Test
    @DisplayName("Feed makes the target opponent lose the amount of life they lost this turn")
    void feedMakesTargetOpponentLoseLifeTheyLostThisTurn() {
        harness.addToBattlefield(player1, new AstarionTheDecadent());
        harness.setLife(player2, 20);
        LifeHistoryFixtures.lostLife(gd, player1.getId(), 7);
        LifeHistoryFixtures.lostLife(gd, player2.getId(), 3);

        resolveEndStep(player1);
        harness.handleListChoice(player1, FEED);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("Feed can't target Astarion's controller")
    void feedCannotTargetItsController() {
        harness.addToBattlefield(player1, new AstarionTheDecadent());
        LifeHistoryFixtures.lostLife(gd, player2.getId(), 3);

        resolveEndStep(player1);
        harness.handleListChoice(player1, FEED);

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Friends makes Astarion's controller gain the amount of life they gained this turn")
    void friendsMakesItsControllerGainLifeTheyGainedThisTurn() {
        harness.addToBattlefield(player1, new AstarionTheDecadent());
        int lifeBefore = gd.getLife(player1.getId());
        LifeHistoryFixtures.gainedLife(gd, player1.getId(), 4);
        LifeHistoryFixtures.gainedLife(gd, player2.getId(), 9);

        resolveEndStep(player1);
        harness.handleListChoice(player1, FRIENDS);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 4);
    }

    @Test
    @DisplayName("Feed counts life lost up to its resolution and doesn't subtract life gained")
    void feedCountsAllLifeLostIncludingLossBeforeResolutionWithoutSubtractingGains() {
        harness.addToBattlefield(player1, new AstarionTheDecadent());
        harness.inMutationScope(() -> harness.getLifeSupport().applyLifeLoss(gd, player2.getId(), 3, "test"));
        harness.inMutationScope(() -> harness.getLifeSupport().applyGainLife(gd, player2.getId(), 2));

        resolveEndStep(player1);
        harness.handleListChoice(player1, FEED);
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.stack).hasSize(1);
        harness.inMutationScope(() -> harness.getLifeSupport().applyLifeLoss(gd, player2.getId(), 2, "test"));
        int lifeBeforeResolution = gd.getLife(player2.getId());
        int controllerLife = gd.getLife(player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, lifeBeforeResolution - 5);
        harness.assertLife(player1, controllerLife);
    }

    @Test
    @DisplayName("Friends counts life gained up to its resolution and doesn't subtract life lost")
    void friendsCountsAllLifeGainedIncludingGainBeforeResolutionWithoutSubtractingLosses() {
        harness.addToBattlefield(player1, new AstarionTheDecadent());
        harness.inMutationScope(() -> harness.getLifeSupport().applyGainLife(gd, player1.getId(), 4));
        harness.inMutationScope(() -> harness.getLifeSupport().applyLifeLoss(gd, player1.getId(), 3, "test"));

        resolveEndStep(player1);
        harness.handleListChoice(player1, FRIENDS);
        assertThat(gd.stack).hasSize(1);
        harness.inMutationScope(() -> harness.getLifeSupport().applyGainLife(gd, player1.getId(), 2));
        int lifeBeforeResolution = gd.getLife(player1.getId());
        int opponentLife = gd.getLife(player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, lifeBeforeResolution + 6);
        harness.assertLife(player2, opponentLife);
    }

    @Test
    @DisplayName("Feed can target an opponent who lost no life, who then loses none")
    void feedCanTargetOpponentWhoLostNoLife() {
        harness.addToBattlefield(player1, new AstarionTheDecadent());
        int lifeBefore = gd.getLife(player2.getId());

        resolveEndStep(player1);
        harness.handleListChoice(player1, FEED);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, lifeBefore);
    }

    @Test
    @DisplayName("Friends can be chosen when its controller gained no life, and gains none")
    void friendsCanBeChosenWhenNoLifeWasGained() {
        harness.addToBattlefield(player1, new AstarionTheDecadent());
        int lifeBefore = gd.getLife(player1.getId());

        resolveEndStep(player1);
        harness.handleListChoice(player1, FRIENDS);
        harness.passBothPriorities();

        harness.assertLife(player1, lifeBefore);
    }

    @Test
    @DisplayName("Doesn't trigger at the beginning of an opponent's end step")
    void doesNotTriggerDuringOpponentsEndStep() {
        harness.addToBattlefield(player1, new AstarionTheDecadent());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.END_STEP);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Feed counts life the opponent lost to Astarion's own combat damage")
    void feedCountsCombatDamage() {
        attackUnblockedWithAstarion();

        resolveEndStep(player1);
        harness.handleListChoice(player1, FEED);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 12);
        harness.assertLife(player1, 24);
    }

    @Test
    @DisplayName("Friends counts life gained from Astarion's own lifelink")
    void friendsCountsLifelink() {
        attackUnblockedWithAstarion();

        resolveEndStep(player1);
        harness.handleListChoice(player1, FRIENDS);
        harness.passBothPriorities();

        harness.assertLife(player1, 28);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Feed can't be chosen when the only opponent has hexproof")
    void feedIsNotOfferedAgainstHexproofOpponent() {
        harness.addToBattlefield(player1, new AstarionTheDecadent());
        harness.addToBattlefield(player2, new LeylineOfSanctity());

        resolveEndStep(player1);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(FRIENDS);
    }

    @Test
    @DisplayName("Feed still resolves after Astarion leaves the battlefield in response")
    void feedResolvesAfterAstarionDies() {
        Permanent astarion = harness.addToBattlefieldAndReturn(player1, new AstarionTheDecadent());
        harness.setLife(player2, 20);
        LifeHistoryFixtures.lostLife(gd, player2.getId(), 3);

        resolveEndStep(player1);
        harness.handleListChoice(player1, FEED);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.setHand(player2, List.of(new LightningBolt(), new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.castAndResolveInstant(player2, 0, astarion.getId());
        harness.castAndResolveInstant(player2, 0, astarion.getId());
        harness.assertInGraveyard(player1, "Astarion, the Decadent");
        resolveAllTriggers();

        harness.assertLife(player2, 17);
    }

    private void attackUnblockedWithAstarion() {
        addCreatureReady(player1, new AstarionTheDecadent());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.withAutoStop(TurnStep.POSTCOMBAT_MAIN, () -> {
            declareAttackers(player1, List.of(0));
            resolveCombat(player1);
        });
        harness.assertLife(player1, 24);
        harness.assertLife(player2, 16);
    }

    private void resolveEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.END_STEP);
        resolveAllTriggers();
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }
}
