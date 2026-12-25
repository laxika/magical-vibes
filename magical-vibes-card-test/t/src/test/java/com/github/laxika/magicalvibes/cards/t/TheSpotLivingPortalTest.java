package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TheSpotLivingPortal.class, FountainOfYouth.class, GrizzlyBears.class, HillGiant.class, Forest.class,
        Shock.class})
class TheSpotLivingPortalTest extends BaseCardTest {

    @Test
    @DisplayName("ETB exiles one nonland permanent and one nonland permanent card, then death returns them")
    void etbExilesTargetsAndDeathReturnsThemToOwnersHands() {
        Permanent battlefieldTarget = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        harness.setGraveyard(player2, List.of(new HillGiant()));
        TheSpotLivingPortal spot = castSpot();
        UUID graveyardTargetId = gd.playerGraveyards.get(player2.getId()).getFirst().getId();

        harness.handleMultiplePermanentsChosen(player1, List.of(battlefieldTarget.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(graveyardTargetId));
        harness.passBothPriorities();

        Permanent spotPermanent = findPermanentByCardId(spot.getId());
        assertThat(gd.getCardsExiledByPermanent(spotPermanent.getId()))
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(battlefieldTarget.getCard().getId(), graveyardTargetId);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getCard().getId().equals(battlefieldTarget.getCard().getId()));
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .noneMatch(card -> card.getId().equals(graveyardTargetId));

        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, spotPermanent);
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).last()
                .extracting(Card::getId)
                .isEqualTo(spot.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(spot.getId()));
        assertThat(gd.playerHands.get(player2.getId()))
                .extracting(Card::getId)
                .contains(battlefieldTarget.getCard().getId(), graveyardTargetId);
        assertThat(gd.getCardsExiledByPermanent(spotPermanent.getId())).isEmpty();
    }

    @Test
    @DisplayName("The ETB allows choosing no targets")
    void etbAllowsNoTargets() {
        TheSpotLivingPortal spot = castSpot();

        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(findPermanentByCardId(spot.getId())).isNotNull();
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    @DisplayName("Only nonland permanents and nonland permanent cards in graveyards can be targeted")
    void targetsOnlyNonlandPermanentsAndNonlandPermanentCards() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        HillGiant creatureCard = new HillGiant();
        harness.setGraveyard(player2, List.of(new Forest(), new Shock(), creatureCard));
        castSpot();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .contains(artifact.getId())
                .doesNotContain(land.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(artifact.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validCardIds())
                .containsExactly(creatureCard.getId());
    }

    @Test
    @DisplayName("A permanent target that died in response isn't exiled from the graveyard; the card target still is")
    void battlefieldTargetThatDiesInResponseIsNotExiledFromGraveyard() {
        Permanent battlefieldTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        HillGiant graveyardTarget = new HillGiant();
        harness.setGraveyard(player2, List.of(graveyardTarget));
        castSpot();
        harness.handleMultiplePermanentsChosen(player1, List.of(battlefieldTarget.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(graveyardTarget.getId()));

        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, battlefieldTarget);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).extracting(Card::getId)
                .contains(battlefieldTarget.getCard().getId())
                .doesNotContain(graveyardTarget.getId());
        assertThat(gd.exiledCards).extracting(entry -> entry.card().getId())
                .contains(graveyardTarget.getId())
                .doesNotContain(battlefieldTarget.getCard().getId());
    }

    @Test
    @DisplayName("A graveyard card alone is exiled and returned to its owner's hand when The Spot dies")
    void graveyardOnlyTargetIsExiledAndReturned() {
        HillGiant target = new HillGiant();
        harness.setGraveyard(player1, List.of(target));
        TheSpotLivingPortal spot = castSpot();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        Permanent spotPermanent = findPermanentByCardId(spot.getId());
        assertThat(gd.getCardsExiledByPermanent(spotPermanent.getId())).extracting(Card::getId)
                .containsExactly(target.getId());
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, spotPermanent);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).contains(target.getId());
        assertThat(gd.playerDecks.get(player1.getId())).last().extracting(Card::getId).isEqualTo(spot.getId());
    }

    @Test
    @DisplayName("The exiled cards stay exiled when The Spot left its graveyard before the death ability resolves")
    void exiledCardsStayExiledWhenSpotLeavesGraveyardBeforeDeathAbilityResolves() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        TheSpotLivingPortal spot = castSpot();
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();
        Permanent spotPermanent = findPermanentByCardId(spot.getId());

        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, spotPermanent);
        harness.getPermanentRemovalService().removeCardFromGraveyardByIdForExile(gd, spot.getId());
        harness.setExile(player1, List.of(spot));
        harness.passBothPriorities();

        assertThat(gd.getCardsExiledByPermanent(spotPermanent.getId())).extracting(Card::getId)
                .containsExactly(target.getCard().getId());
        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getId)
                .doesNotContain(target.getCard().getId());
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId).doesNotContain(spot.getId());
    }

    @Test
    @DisplayName("The Spot can exile itself, which is no death")
    void spotCanTargetItselfWithoutTriggeringDeathAbility() {
        TheSpotLivingPortal spot = castSpot();
        harness.handleMultiplePermanentsChosen(player1, List.of(findPermanentByCardId(spot.getId()).getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(permanent -> permanent.getCard().getId())
                .doesNotContain(spot.getId());
        assertThat(gd.exiledCards).extracting(entry -> entry.card().getId()).contains(spot.getId());
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId).doesNotContain(spot.getId());
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Doesn't put itself away or return the exiled cards once it left the graveyard and came back")
    void doesNothingAfterLeavingTheGraveyardAndComingBack() {
        Permanent battlefieldTarget = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        TheSpotLivingPortal spot = castSpot();
        harness.handleMultiplePermanentsChosen(player1, List.of(battlefieldTarget.getId()));
        harness.passBothPriorities();

        Permanent spotPermanent = findPermanentByCardId(spot.getId());
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, spotPermanent);
        gd.markGraveyardExit(spot.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId).contains(spot.getId());
        assertThat(gd.findExiledCard(battlefieldTarget.getCard().getId())).isNotNull();
    }

    private TheSpotLivingPortal castSpot() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        TheSpotLivingPortal spot = new TheSpotLivingPortal();
        harness.castFromHand(player1, spot, "{3}{W}{B}");
        harness.passBothPriorities();
        return spot;
    }

    private Permanent findPermanentByCardId(UUID cardId) {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(cardId))
                .findFirst()
                .orElseThrow();
    }
}
