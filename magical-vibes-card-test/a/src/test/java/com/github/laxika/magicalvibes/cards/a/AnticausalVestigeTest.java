package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BroodguardElite;
import com.github.laxika.magicalvibes.cards.g.Gravkill;
import com.github.laxika.magicalvibes.cards.i.IntrepidTenderfoot;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.s.SystemsOverride;
import com.github.laxika.magicalvibes.cards.w.WordsOfWind;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnticausalVestige.class, Forest.class, IntrepidTenderfoot.class, WordsOfWind.class,
        BroodguardElite.class, Gravkill.class, SystemsOverride.class})
class AnticausalVestigeTest extends BaseCardTest {

    @Test
    @DisplayName("Only permanent cards within the land count are offered, and X in a mana cost counts as 0")
    void offersOnlyPermanentCardsWithinTheLimitCountingXAsZero() {
        Permanent vestige = addCreatureReady(player1, new AnticausalVestige());
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new Forest());
        }
        harness.setHand(player1, List.of(new Gravkill(), new BroodguardElite(), new AnticausalVestige()));
        harness.setLibrary(player1, List.of(new Forest()));

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, vestige));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.HandCardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.HandCardPick.class);
        assertThat(choice.validIndices()).containsExactlyInAnyOrder(1, 3);
    }

    @Test
    @DisplayName("The player who controlled it as it left draws and puts the permanent, not its owner")
    void lastControllerGetsTheLeavesAbility() {
        Permanent vestige = harness.addToBattlefieldAndReturn(player2, new AnticausalVestige());
        Forest drawnLand = new Forest();
        harness.setHand(player1, List.of(new SystemsOverride(), new Gravkill()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(drawnLand));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player1, 0, vestige.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(vestige);

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castAndResolveInstant(player1, 0, vestige.getId());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnLand);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        assertThat(findPermanent(player1, "Forest").isTapped()).isTrue();
    }

    @Test
    @DisplayName("A warped Vestige exiled by another effect can't be cast from exile on a later turn")
    void exileByAnotherEffectGrantsNoWarpPermission() {
        AnticausalVestige card = new AnticausalVestige();
        harness.setHand(player1, List.of(card, new Gravkill()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castAndResolveInstant(player1, 0, findPermanent(player1, "Anticausal Vestige").getId());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.findExiledCard(card.getId())).isNotNull();

        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(card.getId());
    }

    @Test
    @DisplayName("Warp exiles it at the next end step, and its owner may cast it from exile once that turn has ended")
    void warpExilesAtTheNextEndStepAndGrantsPermissionOnTheNextTurn() {
        AnticausalVestige vestige = new AnticausalVestige();
        harness.setHand(player1, List.of(vestige));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(vestige.getId()));

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Anticausal Vestige");
        assertThat(gd.findExiledCard(vestige.getId())).isNull();
        assertThat(gd.stack).isNotEmpty();

        harness.passBothPriorities();
        assertThat(gd.findExiledCard(vestige.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(vestige.getId());

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());

        harness.passUntil(player2, TurnStep.UPKEEP);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(vestige.getId(), player1.getId());

        harness.passUntil(player1, TurnStep.UPKEEP);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(vestige.getId(), player1.getId());

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.castFromExile(player1, vestige.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(vestige.getId()));
    }

    @Test
    @DisplayName("Leaving the battlefield draws a card, then puts a permanent card within the land count in tapped")
    void leavesBattlefieldAbilityDrawsThenOffersPermanentUpToLandCountTapped() {
        Permanent vestige = addCreatureReady(player1, new AnticausalVestige());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.setLibrary(player1, List.of(new Forest()));
        IntrepidTenderfoot creature = new IntrepidTenderfoot();
        harness.setHand(player1, List.of(creature));

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, vestige));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(card -> card instanceof Forest);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, gd.playerHands.get(player1.getId()).indexOf(creature));

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(creature.getId()) && permanent.isTapped());
        assertThat(gd.playerHands.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(creature.getId()));
    }

    @Test
    @DisplayName("The land just drawn can be put onto the battlefield tapped with no lands controlled")
    void newlyDrawnLandCanEnterTappedWithNoLandsControlled() {
        Permanent vestige = addCreatureReady(player1, new AnticausalVestige());
        Forest drawnLand = new Forest();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(drawnLand));

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, vestige));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnLand);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(findPermanent(player1, "Forest").isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Declining to put a permanent onto the battlefield still draws the card")
    void decliningPermanentPlacementStillDrawsACard() {
        Permanent vestige = addCreatureReady(player1, new AnticausalVestige());
        Forest drawnLand = new Forest();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(drawnLand));

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, vestige));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnLand);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Lands an opponent controls don't raise the mana value limit")
    void opponentLandsDoNotIncreaseTheManaValueLimit() {
        Permanent vestige = addCreatureReady(player1, new AnticausalVestige());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Forest());
        IntrepidTenderfoot creature = new IntrepidTenderfoot();
        Forest drawnLand = new Forest();
        harness.setHand(player1, List.of(creature));
        harness.setLibrary(player1, List.of(drawnLand));

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, vestige));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.HandCardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.HandCardPick.class);
        assertThat(choice.validIndices()).containsExactly(1);
        harness.handleCardChosen(player1, 1);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(creature);
    }

    @Test
    @DisplayName("Lands are counted after the draw, so a land returned by a draw replacement no longer counts")
    void landCountIsDeterminedAfterTheDrawReplacementReturnsALand() {
        harness.addToBattlefield(player1, new WordsOfWind());
        Permanent firstLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        Permanent opposingLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent vestige = addCreatureReady(player1, new AnticausalVestige());
        IntrepidTenderfoot creature = new IntrepidTenderfoot();
        Forest undrawnLand = new Forest();
        harness.setHand(player1, List.of(creature));
        harness.setLibrary(player1, List.of(undrawnLand));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, vestige));
        resolveAllTriggers();
        harness.handlePermanentChosen(player1, firstLand.getId());
        if (gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class) != null) {
            harness.handlePermanentChosen(player2, opposingLand.getId());
        }
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.HandCardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.HandCardPick.class);
        assertThat(choice.validIndices()).containsExactly(1);
        harness.handleCardChosen(player1, 1);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(creature);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(undrawnLand);
    }
}
