package com.github.laxika.magicalvibes.cards.s;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.cards.n.NestInvader;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Staggershock.class, NestInvader.class, SenTriplets.class})
class StaggershockTest extends BaseCardTest {

    @Test
    @DisplayName("Cast from an opponent's hand under Sen Triplets, it goes to its owner's graveyard instead of rebounding")
    void castFromOpponentsHandDoesNotRebound() {
        harness.addToBattlefield(player1, new SenTriplets());
        Staggershock card = new Staggershock();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(card));
        harness.setLife(player2, 20);
        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.RED, 3);

        gs.playFromHandOf(gd, player1, player2.getId(), () -> harness.castInstant(player1, 0, player2.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(gd.findExiledCard(card.getId())).isNull();
        harness.assertInGraveyard(player2, "Staggershock");
        assertThat(gd.delayedStepAbilities(StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    void dealsTwoDamageAndExilesForRebound() {
        harness.setLife(player2, 20);
        Staggershock card = new Staggershock();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(gd.delayedStepAbilities(StepTrigger.Moment.UPKEEP)).isNotEmpty();
    }

    @Test
    void reboundOffersAFreeCastAtNextUpkeep() {
        harness.setLife(player2, 20);
        Staggershock card = new Staggershock();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
        assertThat(gd.findExiledCard(card.getId())).isNull();
        harness.assertInGraveyard(player1, "Staggershock");
        assertThat(gd.delayedStepAbilities(StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    void decliningReboundLeavesTheCardExiled() {
        Staggershock card = new Staggershock();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        harness.assertNotInGraveyard(player1, "Staggershock");
    }

    @Test
    void killsCreatureAndCanChooseADifferentTargetForRebound() {
        Staggershock card = new Staggershock();
        harness.addToBattlefield(player2, new NestInvader());
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.setLife(player2, 20);

        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player2, "Nest Invader"));

        harness.assertNotOnBattlefield(player2, "Nest Invader");
        harness.assertInGraveyard(player2, "Nest Invader");
        assertThat(gd.findExiledCard(card.getId())).isNotNull();

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        harness.assertInGraveyard(player1, "Staggershock");
    }

    @Test
    void reboundWaitsThroughOpponentsUpkeep() {
        Staggershock card = new Staggershock();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castAndResolveInstant(player1, 0, player2.getId());

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.delayedStepAbilities(StepTrigger.Moment.UPKEEP)).isNotEmpty();
        assertThat(gd.findExiledCard(card.getId())).isNotNull();

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, false);
    }

    @Test
    void illegalTargetDoesNotRebound() {
        Staggershock card = new Staggershock();
        harness.addToBattlefield(player2, new NestInvader());
        var targetId = harness.getPermanentId(player2, "Nest Invader");
        harness.setHand(player1, List.of(card, new Staggershock()));
        harness.addMana(player1, ManaColor.RED, 6);

        harness.castInstant(player1, 0, targetId);
        harness.castAndResolveInstant(player1, 0, targetId);
        harness.assertNotOnBattlefield(player2, "Nest Invader");
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(gd.delayedStepAbilities(StepTrigger.Moment.UPKEEP)).hasSize(1);
    }
}
