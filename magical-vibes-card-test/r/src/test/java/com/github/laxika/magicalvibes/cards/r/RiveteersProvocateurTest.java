package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.e.EarwigSquad;
import com.github.laxika.magicalvibes.cards.e.ElderDeepFiend;
import com.github.laxika.magicalvibes.cards.m.Mulldrifter;
import com.github.laxika.magicalvibes.cards.t.TyrantOfValakut;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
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

@CardUsed({RiveteersProvocateur.class, GrizzlyBears.class, Forest.class, Clone.class, EarwigSquad.class,
        ElderDeepFiend.class, TyrantOfValakut.class, Mulldrifter.class})
class RiveteersProvocateurTest extends BaseCardTest {

    @Test
    @DisplayName("A creature card perpetually given blitz and cast for it gains haste, is sacrificed at the next end step and draws a card")
    void etbGrantsBlitzToAChosenCreatureCardWithoutBlitz() {
        Card bears = blitzBearsInHand();

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreatureWithAlternateCost(player1, 1, List.of());
        resolveAllTriggers();

        Permanent blitzed = findPermanent(player1, "Grizzly Bears");
        assertThat(blitzed.getCard()).isSameAs(bears);
        assertThat(gqs.hasKeyword(gd, blitzed, Keyword.HASTE)).isTrue();

        harness.setLibrary(player1, List.of(new Forest()));
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("A card that perpetually gained blitz is no longer a choice for another Provocateur")
    void perpetuallyBlitzedCardIsNotChosenAgain() {
        harness.setHand(player1, List.of(
                new RiveteersProvocateur(), new RiveteersProvocateur(), new GrizzlyBears(), new Forest()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castCreature(player1, 1);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 1);

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PerpetualCreatureCardChoice.class)).isNull();
    }

    @Test
    @DisplayName("A Clone of a creature cast for its perpetual blitz cost has no haste and is not sacrificed")
    void cloneOfBlitzedCreatureIsNotBlitzed() {
        blitzBearsInHand();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreatureWithAlternateCost(player1, 1, List.of());
        resolveAllTriggers();
        Permanent blitzed = findPermanent(player1, "Grizzly Bears");

        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, blitzed.getId());

        Permanent clone = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getName().equals("Clone"))
                .findFirst().orElseThrow();
        assertThat(gqs.hasKeyword(gd, clone, Keyword.HASTE)).isFalse();

        harness.setLibrary(player1, List.of(new Forest()));
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(clone);
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A creature card with a printed prowl cost that gained blitz can be cast for blitz while its prowl mana can be paid")
    void blitzIsCastableOverAnAffordablePrintedProwlCost() {
        Card squad = blitzOnlyCardInHand(new EarwigSquad());
        // Enough for both prowl {2}{B} and blitz {3}{B}{B}; no Goblin or Rogue dealt combat damage, so prowl can't be used.
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castForAlternativeCost(player1, 0, blitzCostId(squad), List.of());
        harness.passBothPriorities();

        Permanent blitzed = findPermanent(player1, "Earwig Squad");
        assertThat(gqs.hasKeyword(gd, blitzed, Keyword.HASTE)).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
    }

    @Test
    @DisplayName("A creature card with a printed emerge cost that gained blitz can be cast for blitz while it could emerge")
    void blitzIsCastableOverAnAffordablePrintedEmergeCost() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Card fiend = blitzOnlyCardInHand(new ElderDeepFiend());
        // Blitz {8}, its mana cost; emerge {5}{U}{U} could also be paid by sacrificing the Bears.
        harness.addMana(player1, ManaColor.BLUE, 8);

        harness.castForAlternativeCost(player1, 0, blitzCostId(fiend), List.of());
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent blitzed = findPermanent(player1, "Elder Deep-Fiend");
        assertThat(gqs.hasKeyword(gd, blitzed, Keyword.HASTE)).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("The printed alternative cost is still the one paid when the cast names it")
    void printedCostIsPaidWhenNamed() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Card fiend = blitzOnlyCardInHand(new ElderDeepFiend());
        harness.addMana(player1, ManaColor.BLUE, 7);
        UUID bears = findPermanent(player1, "Grizzly Bears").getId();

        harness.castForAlternativeCost(player1, 0, HandAlternativeCost.PRINTED_ID, List.of(bears));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent emerged = findPermanent(player1, "Elder Deep-Fiend");
        assertThat(emerged.getCard()).isSameAs(fiend);
        assertThat(gqs.hasKeyword(gd, emerged, Keyword.HASTE)).isFalse();
        harness.assertInGraveyard(player1, "Grizzly Bears");
        // Emerge {5}{U}{U} reduced by the Bears' mana value 2.
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @DisplayName("A surge card cast for the blitz it gained is not cast for its surge cost")
    void blitzIsNotTheSurgeCost() {
        Card tyrant = blitzOnlyCardInHand(new TyrantOfValakut());
        // The Provocateur was another spell cast this turn, so surge would be available too.
        harness.addMana(player1, ManaColor.RED, 7);

        harness.castForAlternativeCost(player1, 0, blitzCostId(tyrant), List.of());
        harness.passBothPriorities();

        Permanent blitzed = findPermanent(player1, "Tyrant of Valakut");
        assertThat(gqs.hasKeyword(gd, blitzed, Keyword.HASTE)).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("An evoke card cast for the blitz it gained is not evoked, so it isn't sacrificed as it enters")
    void blitzIsNotTheEvokeCost() {
        Card mulldrifter = blitzOnlyCardInHand(new Mulldrifter());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castForAlternativeCost(player1, 0, blitzCostId(mulldrifter), List.of());
        harness.passBothPriorities();
        resolveAllTriggers();

        Permanent blitzed = findPermanent(player1, "Mulldrifter");
        assertThat(gqs.hasKeyword(gd, blitzed, Keyword.HASTE)).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    /**
     * Casts a Provocateur from a hand of [Provocateur, {@code card}] and gives {@code card} blitz; the hand is then
     * [{@code card}].
     */
    private Card blitzOnlyCardInHand(Card card) {
        harness.setHand(player1, List.of(new RiveteersProvocateur(), card));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(card);
        return card;
    }

    private String blitzCostId(Card card) {
        return gqs.handAlternativeCosts(gd, player1.getId(), card, null).stream()
                .filter(cost -> cost.cast().blitz())
                .map(HandAlternativeCost::id)
                .findFirst().orElseThrow();
    }

    /** Casts a Provocateur and gives the Grizzly Bears in hand blitz; the hand is then [Provocateur, Bears, Forest]. */
    private Card blitzBearsInHand() {
        harness.setHand(player1, List.of(
                new RiveteersProvocateur(), new RiveteersProvocateur(), new GrizzlyBears(), new Forest()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        PendingInteraction.PerpetualCreatureCardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PerpetualCreatureCardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIndices()).containsExactly(1);
        Card bears = gd.playerHands.get(player1.getId()).get(1);
        harness.handleCardChosen(player1, 1);
        assertThat(gd.playerHands.get(player1.getId()).get(1)).isSameAs(bears);
        return bears;
    }
}
