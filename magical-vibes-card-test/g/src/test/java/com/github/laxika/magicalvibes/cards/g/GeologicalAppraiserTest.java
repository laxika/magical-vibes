package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.r.RuleOfLaw;
import com.github.laxika.magicalvibes.cards.a.AltarsReap;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.a.Abrade;
import com.github.laxika.magicalvibes.cards.b.BrazenBlademaster;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.InscriptionOfRuin;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GeologicalAppraiser.class, Forest.class, GrizzlyBears.class, HillGiant.class,
        BrazenBlademaster.class, Abrade.class, InscriptionOfRuin.class})
class GeologicalAppraiserTest extends BaseCardTest {

    @Test
    @DisplayName("When Geological Appraiser enters after being cast, it discovers 3")
    void discoversThreeWhenCast() {
        GrizzlyBears discovered = new GrizzlyBears();
        Forest land = new Forest();
        HillGiant tooExpensive = new HillGiant();
        castAppraiser(List.of(land, tooExpensive, discovered));

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).containsExactly(discovered);

        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).contains(discovered);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(land, tooExpensive);
    }

    @Test
    @DisplayName("Discover 3 can cast the found card without paying its mana cost")
    void castsDiscoveredCardForFree() {
        GrizzlyBears discovered = new GrizzlyBears();
        castAppraiser(List.of(discovered));

        harness.handleCardChosen(player1, 0);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == discovered
                && entry.getEntryType() == StackEntryType.CREATURE_SPELL);
    }

    @Test
    @DisplayName("Entering without being cast does not trigger discover")
    void doesNotDiscoverWhenPutOntoBattlefield() {
        BrazenBlademaster top = new BrazenBlademaster();
        harness.setLibrary(player1, List.of(top));

        harness.enterBattlefieldAndReturn(player1, new GeologicalAppraiser());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(top);
    }

    @Test
    @DisplayName("Discover accepts mana value exactly three and leaves unrevealed cards above the rest")
    void discoversAtBoundaryAndBottomsOnlyExiledCards() {
        Forest skipped = new Forest();
        BrazenBlademaster discovered = new BrazenBlademaster();
        Forest unrevealed = new Forest();
        castAppraiser(List.of(skipped, discovered, unrevealed));

        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).contains(discovered);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(unrevealed, skipped);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Discover with no qualifying card returns all skipped cards to the library")
    void returnsAllCardsWhenNoCardQualifies() {
        Forest land = new Forest();
        HillGiant tooExpensive = new HillGiant();
        castAppraiser(List.of(land, tooExpensive));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(land, tooExpensive);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Geological Appraiser");
    }

    @Test
    @DisplayName("Discover with an empty library finishes without a choice")
    void finishesWithEmptyLibrary() {
        castAppraiser(List.of());

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Geological Appraiser");
    }

    @Test
    @DisplayName("Discover still resolves after Geological Appraiser dies in response")
    void discoversAfterSourceLeavesBattlefield() {
        BrazenBlademaster discovered = new BrazenBlademaster();
        harness.setLibrary(player1, List.of(discovered));
        harness.setHand(player1, List.of(new GeologicalAppraiser()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.setHand(player2, List.of(new Abrade()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.castModalInstant(player2, 0, 0,
                List.of(harness.getPermanentId(player1, "Geological Appraiser")));
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Geological Appraiser");
        harness.assertNotOnBattlefield(player1, "Geological Appraiser");
        resolveAllTriggers();

        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).contains(discovered);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A discovered spell may be kicked before its modes, then choose two modes and take both targets")
    void discoveredInscriptionMayBeKickedAndChooseTwoModes() {
        InscriptionOfRuin inscription = new InscriptionOfRuin();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new Forest(), new Forest()));
        castAppraiser(List.of(inscription));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.handleCardChosen(player1, 0);
        assertThat(harness.promptText(player1)).contains("kicker");
        harness.handleListChoice(player1, "Pay the kicker cost ({2}{B}{B})");
        harness.handleListChoice(player1, "Target opponent discards two cards");
        harness.handleListChoice(player1, "Destroy target creature with mana value 3 or less");
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player1, bears.getId());
        assertThat(gd.stack.getLast().getTargetIds()).containsExactly(player2.getId(), bears.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A discovered spell that isn't kicked chooses only one mode")
    void discoveredInscriptionNotKickedChoosesOneMode() {
        InscriptionOfRuin inscription = new InscriptionOfRuin();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new Forest(), new Forest()));
        castAppraiser(List.of(inscription));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.handleCardChosen(player1, 0);
        harness.handleListChoice(player1, "Don't pay the kicker cost");
        harness.handleListChoice(player1, "Destroy target creature with mana value 3 or less");
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
    }

    private void castAppraiser(List<com.github.laxika.magicalvibes.model.Card> library) {
        harness.setLibrary(player1, library);
        harness.setHand(player1, List.of(new GeologicalAppraiser()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
    }

    @Test
    @DisplayName("The other cards discover exiled are still in exile while the discovered card is being cast (CR 701.57a)")
    void restStaysInExileWhileTheDiscoveredCardIsCast() {
        Card skipped = new Forest();
        Card shock = new Shock();
        castAppraiser(List.of(skipped, shock));
        harness.handleCardChosen(player1, 0);

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(skipped);

        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(skipped);
    }

    @Test
    @DisplayName("A discovered card that can't be cast isn't offered and goes to hand (CR 608.2d, 701.57a)")
    void uncastableDiscoveredCardGoesToHand() {
        Card reap = new AltarsReap();
        harness.addToBattlefield(player2, new RuleOfLaw());
        castAppraiser(List.of(reap));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(reap);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }
}
