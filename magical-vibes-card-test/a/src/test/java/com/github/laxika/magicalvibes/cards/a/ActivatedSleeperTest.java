package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RavenousRats;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CardSubtype;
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

@CardUsed({ActivatedSleeper.class, Clone.class, GrizzlyBears.class, Shock.class, RavenousRats.class})
class ActivatedSleeperTest extends BaseCardTest {

    @Test
    @DisplayName("Copies a creature card that died this turn and is a Phyrexian in addition to its other types")
    void copiesCreaturePutIntoGraveyardFromBattlefieldThisTurnAndAddsPhyrexian() {
        GrizzlyBears diedThisTurn = new GrizzlyBears();
        GrizzlyBears notFromBattlefield = new GrizzlyBears();
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, diedThisTurn);
        harness.setGraveyard(player2, List.of(notFromBattlefield));

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, permanent.getId());

        ActivatedSleeper sleeperCard = new ActivatedSleeper();
        harness.castFromHand(player1, sleeperCard, "{2}{B}");
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(diedThisTurn.getId());

        harness.handleMultipleCardsChosen(player1, List.of(diedThisTurn.getId()));

        Permanent sleeper = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getOriginalCard().getId().equals(sleeperCard.getId()))
                .findFirst()
                .orElseThrow();
        assertThat(sleeper.getCard().getPower()).isEqualTo(2);
        assertThat(sleeper.getCard().getToughness()).isEqualTo(2);
        assertThat(sleeper.getCard().getSubtypes()).contains(CardSubtype.BEAR, CardSubtype.PHYREXIAN);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(diedThisTurn);
    }

    @Test
    @DisplayName("Offers no copy when the only creature card in a graveyard wasn't put there from the battlefield")
    void doesNotOfferCreatureThatEnteredTheGraveyardAnotherWay() {
        GrizzlyBears notFromBattlefield = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(notFromBattlefield));
        ActivatedSleeper sleeper = new ActivatedSleeper();
        harness.castFromHand(player1, sleeper, "{2}{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(sleeper);
    }

    @Test
    @DisplayName("Declining the copy makes it enter as a 0/0 that dies")
    void mayDeclineCopyEvenWithAnEligibleCreature() {
        GrizzlyBears bears = new GrizzlyBears();
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, bears);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, permanent.getId());

        ActivatedSleeper sleeper = new ActivatedSleeper();
        harness.castFromHand(player1, sleeper, "{2}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(sleeper);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(bears);
    }

    @Test
    @DisplayName("Can be cast on an opponent's turn to copy a creature card in its controller's own graveyard")
    void canCopyFromOwnGraveyardAtInstantSpeedOnOpponentsTurn() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        GrizzlyBears bears = new GrizzlyBears();
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, bears);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, permanent.getId());

        ActivatedSleeper sleeper = new ActivatedSleeper();
        harness.castFromHand(player1, sleeper, "{2}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        Permanent copy = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(copy.getOriginalCard()).isSameAs(sleeper);
        assertThat(copy.getCard().getSubtypes()).contains(CardSubtype.BEAR, CardSubtype.PHYREXIAN);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears).doesNotContain(sleeper);

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, copy.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears, sleeper);
    }

    @Test
    @DisplayName("Offers no copy of a creature card that died on a previous turn")
    void doesNotOfferCreatureThatDiedOnPreviousTurn() {
        GrizzlyBears bears = new GrizzlyBears();
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, bears);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, permanent.getId());
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        ActivatedSleeper sleeper = new ActivatedSleeper();
        harness.castFromHand(player1, sleeper, "{2}{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(sleeper);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(bears);
    }

    @Test
    @DisplayName("The copied card's enters ability triggers and can target only an opponent")
    void copiedEnterAbilityRetainsItsOpponentOnlyTargetRestriction() {
        RavenousRats rats = new RavenousRats();
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, rats);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, permanent.getId());

        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.castFromHand(player1, new ActivatedSleeper(), "{2}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(rats.getId()));

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validPlayerIds()).containsExactly(player2.getId());
        assertThat(choice.validPermanentIds()).isEmpty();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(rats);
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Copying a Clone that died offers Clone's own copy, which overwrites the added Phyrexian type")
    void copyingDeadCloneOffersItsCopyReplacement() {
        Clone clone = new Clone();
        harness.addToBattlefield(player2, clone);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(clone);

        harness.castFromHand(player1, new ActivatedSleeper(), "{2}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(clone.getId()));

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());

        Permanent copy = findPermanent(player1, "Grizzly Bears");
        assertThat(copy.getCard().getSubtypes()).containsExactly(CardSubtype.BEAR);
    }

    @Test
    @DisplayName("Copying another Activated Sleeper that died offers the copied card's own graveyard copy")
    void copyingDeadSleeperOffersItsCopyReplacement() {
        ActivatedSleeper deadSleeper = new ActivatedSleeper();
        GrizzlyBears bears = new GrizzlyBears();
        harness.addToBattlefield(player2, deadSleeper);
        Permanent bearsPermanent = harness.addToBattlefieldAndReturn(player2, bears);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, bearsPermanent.getId());
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactlyInAnyOrder(deadSleeper, bears);

        harness.castFromHand(player1, new ActivatedSleeper(), "{2}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(deadSleeper.getId()));

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        Permanent copy = findPermanent(player1, "Grizzly Bears");
        assertThat(copy.getCard().getSubtypes())
                .containsExactlyInAnyOrder(CardSubtype.BEAR, CardSubtype.PHYREXIAN);
    }
}
