package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GlassdustHulk;
import com.github.laxika.magicalvibes.cards.g.GoForBlood;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.ImposingVantasaur;
import com.github.laxika.magicalvibes.cards.i.IrrigatedFarmland;
import com.github.laxika.magicalvibes.cards.o.ObstinateFamiliar;
import com.github.laxika.magicalvibes.cards.q.QuantumRiddler;
import com.github.laxika.magicalvibes.cards.s.SolRing;
import com.github.laxika.magicalvibes.cards.s.SwallowWhole;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({UnpredictableCyclone.class, ImposingVantasaur.class, IrrigatedFarmland.class, GlassdustHulk.class,
        Forest.class, GrizzlyBears.class, SolRing.class, QuantumRiddler.class, GoForBlood.class, SwallowWhole.class,
        ObstinateFamiliar.class})
class UnpredictableCycloneTest extends BaseCardTest {

    /** Cycles the card at index 0 of player 1's hand and resolves the cycling ability. */
    private void cycleFirstCardInHand() {
        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Cycling another nonland card exiles until a card sharing a card type and offers it for free")
    void cyclingDigsToSharedTypeAndOffersFreeCast() {
        harness.addToBattlefield(player1, new UnpredictableCyclone());
        Card land = new Forest();
        Card creature = new GrizzlyBears();
        harness.setHand(player1, List.of(new ImposingVantasaur()));
        harness.setLibrary(player1, List.of(land, creature));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        cycleFirstCardInHand();
        assertThat(gd.findExiledCard(land.getId())).isNotNull();
        assertThat(gd.findExiledCard(creature.getId())).isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Imposing Vantasaur");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.findExiledCard(land.getId())).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
    }

    @Test
    @DisplayName("Stops at the first card that shares any of the cycled card's card types")
    void stopsAtFirstCardSharingAnyType() {
        harness.addToBattlefield(player1, new UnpredictableCyclone());
        Card land = new Forest();
        Card artifact = new SolRing();
        Card creature = new GrizzlyBears();
        harness.setHand(player1, List.of(new GlassdustHulk()));
        harness.setLibrary(player1, List.of(land, artifact, creature));
        harness.addMana(player1, ManaColor.WHITE, 1);

        cycleFirstCardInHand();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Sol Ring");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(creature, land);
    }

    @Test
    @DisplayName("Declining the free cast puts every exiled card on the bottom")
    void decliningFreeCastBottomsAllExiledCards() {
        harness.addToBattlefield(player1, new UnpredictableCyclone());
        Card top = new GrizzlyBears();
        Card land = new Forest();
        Card creature = new GrizzlyBears();
        harness.setHand(player1, List.of(new ImposingVantasaur()));
        harness.setLibrary(player1, List.of(land, creature, top));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        cycleFirstCardInHand();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Imposing Vantasaur");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.findExiledCard(land.getId())).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(top);
        assertThat(gd.playerDecks.get(player1.getId())).contains(land, creature);
    }

    @Test
    @DisplayName("With no card sharing a type, the whole library goes back and no card is drawn")
    void noSharedTypeBottomsExiledCards() {
        harness.addToBattlefield(player1, new UnpredictableCyclone());
        Card first = new Forest();
        Card second = new Forest();
        harness.setHand(player1, List.of(new ImposingVantasaur()));
        harness.setLibrary(player1, List.of(first, second));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        cycleFirstCardInHand();

        harness.assertInGraveyard(player1, "Imposing Vantasaur");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(first, second);
    }

    @Test
    @DisplayName("With an empty library the draw is still replaced, so its player doesn't draw from it")
    void emptyLibraryDrawIsStillReplaced() {
        harness.addToBattlefield(player1, new UnpredictableCyclone());
        harness.setHand(player1, List.of(new ImposingVantasaur()));
        harness.setLibrary(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        cycleFirstCardInHand();

        assertThat(gd.playersAttemptedDrawFromEmptyLibrary).doesNotContain(player1.getId());
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Cycling a land is not replaced")
    void cyclingLandDrawsNormally() {
        harness.addToBattlefield(player1, new UnpredictableCyclone());
        Card creature = new GrizzlyBears();
        harness.setHand(player1, List.of(new IrrigatedFarmland()));
        harness.setLibrary(player1, List.of(creature));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        cycleFirstCardInHand();

        harness.assertInGraveyard(player1, "Irrigated Farmland");
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(creature);
    }

    @Test
    @DisplayName("A draw no cycling ability causes is not replaced")
    void nonCyclingDrawIsNotReplaced() {
        harness.addToBattlefield(player1, new UnpredictableCyclone());
        Card drawn = new GrizzlyBears();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(drawn));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Each draw a doubled cycling draw makes is replaced, one after the other")
    void eachDrawOfTheCyclingInstructionIsReplaced() {
        harness.addToBattlefield(player1, new UnpredictableCyclone());
        harness.addToBattlefield(player1, new QuantumRiddler());
        harness.setHand(player1, List.of(new ImposingVantasaur()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        cycleFirstCardInHand();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
        assertThat(gd.pendingCardDraws).isEmpty();
    }

    @Test
    @DisplayName("A card that can't be cast for lack of a target goes to the bottom with the rest")
    void uncastableSpellWithNoTargetsReturnsToLibrary() {
        harness.addToBattlefield(player1, new UnpredictableCyclone());
        Card land = new Forest();
        Card spell = new GoForBlood();
        Card remaining = new Forest();
        harness.setHand(player1, List.of(new GoForBlood()));
        harness.setLibrary(player1, List.of(land, spell, remaining));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        cycleFirstCardInHand();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(remaining);
        assertThat(gd.playerDecks.get(player1.getId())).contains(land, spell);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A mandatory additional cost that can't be paid leaves the card uncast")
    void unpayableAdditionalCostReturnsSpellToLibrary() {
        harness.addToBattlefield(player1, new UnpredictableCyclone());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ImposingVantasaur());
        target.tap();
        Card spell = new SwallowWhole();
        harness.setHand(player1, List.of(new GoForBlood()));
        harness.setLibrary(player1, List.of(spell));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        cycleFirstCardInHand();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(spell);
        harness.assertOnBattlefield(player2, "Imposing Vantasaur");
    }

    @Test
    @DisplayName("The other exiled cards stay exiled while the free spell is being cast")
    void otherExiledCardsStayExiledUntilSpellIsCast() {
        harness.addToBattlefield(player1, new UnpredictableCyclone());
        harness.addToBattlefield(player1, new ImposingVantasaur());
        harness.addToBattlefield(player2, new ImposingVantasaur());
        Card land = new Forest();
        Card spell = new GoForBlood();
        Card remaining = new Forest();
        harness.setHand(player1, List.of(new GoForBlood()));
        harness.setLibrary(player1, List.of(land, spell, remaining));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        cycleFirstCardInHand();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(gd.findExiledCard(land.getId())).isNotNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(remaining);
    }

    @Test
    @DisplayName("Cycling Unpredictable Cyclone with no other Cyclone draws normally")
    void cyclingCycloneItselfWithoutAnotherCopyDrawsNormally() {
        Card drawn = new ImposingVantasaur();
        harness.setHand(player1, List.of(new UnpredictableCyclone()));
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        cycleFirstCardInHand();

        harness.assertInGraveyard(player1, "Unpredictable Cyclone");
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Another Unpredictable Cyclone replaces the draw of cycling a Cyclone")
    void anotherCycloneReplacesCyclingACyclone() {
        harness.addToBattlefield(player1, new UnpredictableCyclone());
        Card match = new UnpredictableCyclone();
        harness.setHand(player1, List.of(new UnpredictableCyclone()));
        harness.setLibrary(player1, List.of(match));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        cycleFirstCardInHand();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Unpredictable Cyclone");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(match);
    }

    @Test
    @DisplayName("An opponent's Cyclone doesn't replace your cycling draw")
    void opponentsCycloneDoesNotReplaceYourCyclingDraw() {
        harness.addToBattlefield(player2, new UnpredictableCyclone());
        Card drawn = new ImposingVantasaur();
        harness.setHand(player1, List.of(new ImposingVantasaur()));
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        cycleFirstCardInHand();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A face-down Unpredictable Cyclone has no text, so a cycling draw is not replaced")
    void faceDownCycloneDoesNotReplaceCyclingDraw() {
        harness.addToBattlefieldAndReturn(player1, new UnpredictableCyclone())
                .setFaceDown(2, 2, Set.of(CardType.CREATURE));
        Card drawn = new ImposingVantasaur();
        harness.setHand(player1, List.of(new ImposingVantasaur()));
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        cycleFirstCardInHand();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("With another draw replacement, the cycling player chooses which applies")
    void cyclingPlayerChoosesAmongReplacements() {
        harness.addToBattlefield(player1, new UnpredictableCyclone());
        harness.addToBattlefield(player1, new ObstinateFamiliar());
        Card creature = new GrizzlyBears();
        harness.setHand(player1, List.of(new ImposingVantasaur()));
        harness.setLibrary(player1, List.of(creature));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        cycleFirstCardInHand();

        PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(order).isNotNull();
        assertThat(order.options()).containsExactlyInAnyOrder("Unpredictable Cyclone", "Obstinate Familiar");
        harness.handleListChoice(player1, "Obstinate Familiar");
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(creature);
    }
}
