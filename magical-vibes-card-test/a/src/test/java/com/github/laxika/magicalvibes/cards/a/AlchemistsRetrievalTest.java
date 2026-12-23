package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.CastRequest;
import java.util.EnumSet;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HonoredHeirloom;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlchemistsRetrieval.class, GrizzlyBears.class, HonoredHeirloom.class, Island.class, Twincast.class})
class AlchemistsRetrievalTest extends BaseCardTest {

    @Test
    @DisplayName("Cast for its mana cost, it returns a creature you control to its owner's hand")
    void normalCastReturnsNonlandPermanentYouControl() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AlchemistsRetrieval()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Cast for its mana cost, it can't target an opponent's permanent")
    void normalCastCannotTargetOpponentPermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AlchemistsRetrieval()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("you control");
    }

    @Test
    @DisplayName("Cast for its cleave cost, it returns an opponent's creature to its owner's hand")
    void cleaveCastReturnsAnyNonlandPermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AlchemistsRetrieval()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstantWithAlternateCost(player1, 0, target.getId(), List.of());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Cast for its cleave cost, it can't target a land")
    void cleaveCastCannotTargetLand() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Island());
        harness.setHand(player1, List.of(new AlchemistsRetrieval()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstantWithAlternateCost(player1, 0, target.getId(), List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("nonland permanent");
    }

    @Test
    @DisplayName("Cast for its mana cost, it can't target a land you control")
    void normalCastCannotTargetLandYouControl() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new Island());
        harness.setHand(player1, List.of(new AlchemistsRetrieval()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cast for its mana cost, it returns a noncreature permanent you control to its owner's hand")
    void normalCastReturnsNoncreaturePermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new HonoredHeirloom());
        harness.setHand(player1, List.of(new AlchemistsRetrieval()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Honored Heirloom");
        harness.assertInHand(player1, "Honored Heirloom");
        harness.assertInGraveyard(player1, "Alchemist's Retrieval");
    }

    @Test
    @DisplayName("Cast for its cleave cost, it returns an opponent's noncreature permanent to that player's hand")
    void cleaveCastReturnsOpponentsNoncreaturePermanentToTheirHand() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new HonoredHeirloom());
        harness.setHand(player1, List.of(new AlchemistsRetrieval()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstantWithAlternateCost(player1, 0, target.getId(), List.of());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Honored Heirloom");
        harness.assertInHand(player2, "Honored Heirloom");
        harness.assertNotInHand(player1, "Honored Heirloom");
        harness.assertInGraveyard(player1, "Alchemist's Retrieval");
    }

    @Test
    @DisplayName("A card frozen at game setup can be cast for its cleave cost")
    void cleaveCastWorksForFrozenCard() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        AlchemistsRetrieval retrieval = new AlchemistsRetrieval();
        // Game setup freezes every deck card; setHand bypasses setup, so freeze explicitly.
        retrieval.freeze();
        harness.setHand(player1, List.of(retrieval));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstantWithAlternateCost(player1, 0, target.getId(), List.of());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("It is offered as castable for its cleave cost when only an opponent controls a nonland permanent")
    void cleaveCastIsOfferedWhenOnlyOpponentHasTarget() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AlchemistsRetrieval()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).contains(0);
    }

    @Test
    @DisplayName("It isn't offered as castable when only its mana cost is affordable and you control no nonland permanent")
    void notOfferedWithoutCleaveManaWhenOnlyOpponentHasTarget() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AlchemistsRetrieval()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).doesNotContain(0);
    }

    @Test
    @DisplayName("A copy of a cleaved spell can be given a target its controller doesn't control")
    void copyOfCleavedSpellKeepsBroaderTargeting() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent heirloom = harness.addToBattlefieldAndReturn(player1, new HonoredHeirloom());
        AlchemistsRetrieval retrieval = new AlchemistsRetrieval();
        harness.setHand(player1, List.of(retrieval));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstantWithAlternateCost(player1, 0, bears.getId(), List.of());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, retrieval.getId());
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, heirloom.getId());
        harness.passBothPriorities();

        harness.assertInHand(player1, "Honored Heirloom");
        harness.assertOnBattlefield(player2, "Grizzly Bears");

        harness.passBothPriorities();

        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Cast step by step for its cleave cost, it asks for any nonland permanent and leaves the frozen card as printed")
    void stepwiseCleaveCastOffersOpponentsPermanent() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new Island());
        AlchemistsRetrieval retrieval = new AlchemistsRetrieval();
        retrieval.freeze();
        harness.setHand(player1, List.of(retrieval));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.ensurePriority(player1);

        gs.playCard(gd, player1, CastRequest.forCard(0).forceAlternateCost(true)
                .openSteps(EnumSet.allOf(CastStep.class)).build());

        assertThat(gd.interaction.activeInteraction()).isInstanceOfSatisfying(
                PendingInteraction.PermanentChoice.class,
                choice -> assertThat(choice.validIds()).containsExactly(bears.getId()));
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        harness.assertInHand(player2, "Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(retrieval);
        assertThat(retrieval.getCastTimeTargetFilter()).isNull();
    }
}
