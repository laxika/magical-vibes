package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GurmagAngler;
import com.github.laxika.magicalvibes.cards.i.IvyElemental;
import com.github.laxika.magicalvibes.cards.r.RiveteersRequisitioner;
import com.github.laxika.magicalvibes.cards.s.SiegeWurm;
import com.github.laxika.magicalvibes.cards.t.TorporOrb;
import com.github.laxika.magicalvibes.cards.t.Trinisphere;
import com.github.laxika.magicalvibes.cards.w.WorkshopWarchief;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.cast.CastLegality;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HenzieToolboxTorre.class, AirElemental.class, GrizzlyBears.class,
        IvyElemental.class, RiveteersRequisitioner.class, WorkshopWarchief.class, TorporOrb.class,
        FutureSight.class, GurmagAngler.class, SiegeWurm.class, Trinisphere.class})
class HenzieToolboxTorreTest extends BaseCardTest {

    @Test
    @DisplayName("Grants blitz to creature spells with mana value 4 or greater")
    void grantsBlitzToLargeCreatureSpells() {
        harness.addToBattlefield(player1, new HenzieToolboxTorre());
        harness.setHand(player1, List.of(new AirElemental()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        resolveAllTriggers();

        Permanent elemental = findPermanent(player1, "Air Elemental");
        assertThat(gqs.hasKeyword(gd, elemental, Keyword.HASTE)).isTrue();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Air Elemental");
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A creature cast for the granted blitz cost draws one card when it dies, not two")
    void grantedBlitzDrawsOneCardOnDeath() {
        harness.addToBattlefield(player1, new HenzieToolboxTorre());
        harness.setHand(player1, List.of(new AirElemental()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new IvyElemental()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        resolveAllTriggers();
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Air Elemental");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Commander casts reduce the generic portion of blitz costs")
    void commanderCastCountReducesBlitzCost() {
        gd.recordCommanderCastFromCommandZone(player1.getId());
        harness.addToBattlefield(player1, new HenzieToolboxTorre());
        harness.setHand(player1, List.of(new AirElemental()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Air Elemental"), Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Does not grant blitz to creature spells with mana value less than 4")
    void doesNotGrantBlitzToSmallCreatureSpells() {
        harness.addToBattlefield(player1, new HenzieToolboxTorre());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castCreatureWithAlternateCost(player1, 0, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void reducesPrintedBlitzCostOfSmallCreature() {
        gd.recordCommanderCastFromCommandZone(player1.getId());
        harness.addToBattlefield(player1, new HenzieToolboxTorre());
        harness.setHand(player1, List.of(new RiveteersRequisitioner()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Riveteers Requisitioner"), Keyword.HASTE)).isTrue();
    }

    @Test
    void canUseGrantedBlitzInsteadOfMoreExpensivePrintedBlitz() {
        harness.addToBattlefield(player1, new HenzieToolboxTorre());
        harness.setHand(player1, List.of(new WorkshopWarchief()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castForAlternativeCost(player1, 0, HandAlternativeCost.Source.GRANTED_BLITZ.id(), List.of());
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Workshop Warchief"), Keyword.HASTE)).isTrue();
    }

    @Test
    void chosenXCountsTowardBlitzEligibility() {
        harness.addToBattlefield(player1, new HenzieToolboxTorre());
        harness.setHand(player1, List.of(new IvyElemental()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        casts.playCardWithAlternateCost(player1, 0, 3, null, null, List.of());
        resolveAllTriggers();

        Permanent elemental = findPermanent(player1, "Ivy Elemental");
        assertThat(elemental.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, elemental, Keyword.HASTE)).isTrue();
    }

    @Test
    void normalCastDoesNotGainBlitzBenefitsOrEndStepSacrifice() {
        harness.addToBattlefield(player1, new HenzieToolboxTorre());
        harness.setHand(player1, List.of(new AirElemental()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Air Elemental"), Keyword.HASTE)).isFalse();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Air Elemental");
    }

    @Test
    void reductionCannotPayColoredMana() {
        for (int i = 0; i < 5; i++) {
            gd.recordCommanderCastFromCommandZone(player1.getId());
        }
        harness.addToBattlefield(player1, new HenzieToolboxTorre());
        harness.setHand(player1, List.of(new AirElemental()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castCreatureWithAlternateCost(player1, 0, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void doesNotGrantBlitzToOpponentsSpells() {
        harness.addToBattlefield(player2, new HenzieToolboxTorre());
        harness.setHand(player1, List.of(new AirElemental()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castCreatureWithAlternateCost(player1, 0, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void blitzHasteAndSacrificeDoNotDependOnEnterTriggers() {
        harness.addToBattlefield(player1, new HenzieToolboxTorre());
        harness.addToBattlefield(player1, new TorporOrb());
        harness.setHand(player1, List.of(new AirElemental()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Air Elemental"), Keyword.HASTE)).isTrue();
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Air Elemental");
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A creature spell cast from the top of the library has blitz, wherever it is cast from")
    void creatureCastFromTheLibraryHasBlitz() {
        harness.addToBattlefield(player1, new HenzieToolboxTorre());
        harness.addToBattlefield(player1, new FutureSight());
        harness.setLibrary(player1, List.of(new AirElemental(), new GrizzlyBears()));
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castNaming(HandAlternativeCost.Source.GRANTED_BLITZ.id(), () -> harness.castFromLibraryTop(player1));
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Air Elemental"), Keyword.HASTE)).isTrue();
    }

    /**
     * An alternative cost replaces only the mana cost: additional costs, reductions, a minimum total cost and what
     * delve and convoke pay count from it (CR 601.2f, 118.9d).
     */
    @Nested
    @DisplayName("The granted blitz cost is paid as the total cost it is a part of")
    class TotalCost {

        @Test
        @DisplayName("Delve pays its generic mana")
        void delve() {
            harness.addToBattlefield(player1, new HenzieToolboxTorre());
            harness.setGraveyard(player1, graveyard(7));
            harness.setHand(player1, List.of(new GurmagAngler()));
            harness.addMana(player1, ManaColor.BLACK, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 4);

            assertBlitzAvailable(true);
            blitz(() -> harness.castCreatureWithMultipleGraveyardExile(player1, 0, List.of(0, 1)));

            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(2);
            resolveAllTriggers();
            assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Gurmag Angler"), Keyword.HASTE)).isTrue();
        }

        @Test
        @DisplayName("Delve can exile no more cards than the reduced blitz cost has generic mana")
        void delveMaximum() {
            gd.recordCommanderCastFromCommandZone(player1.getId());
            harness.addToBattlefield(player1, new HenzieToolboxTorre());
            harness.setGraveyard(player1, graveyard(7));
            harness.setHand(player1, List.of(new GurmagAngler()));
            harness.addMana(player1, ManaColor.BLACK, 1);

            assertThatThrownBy(() -> blitz(() -> harness.castCreatureWithMultipleGraveyardExile(player1, 0,
                    List.of(0, 1, 2, 3, 4, 5)))).hasMessageContaining("Cannot exile more cards for delve");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
            assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(7);

            blitz(() -> harness.castCreatureWithMultipleGraveyardExile(player1, 0, List.of(0, 1, 2, 3, 4)));

            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(5);
        }

        @Test
        @DisplayName("Convoked creatures pay its colored and generic mana")
        void convoke() {
            harness.addToBattlefield(player1, new HenzieToolboxTorre());
            Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setHand(player1, List.of(new SiegeWurm()));
            harness.addMana(player1, ManaColor.GREEN, 5);

            assertBlitzAvailable(true);
            blitz(() -> harness.castCreatureWithConvoke(player1, 0, List.of(first.getId(), second.getId())));

            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            assertThat(first.isTapped()).isTrue();
            assertThat(second.isTapped()).isTrue();
        }

        @Test
        @DisplayName("A minimum total cost applies to it after its reduction")
        void minimumTotalCost() {
            IntStream.range(0, 4).forEach(i -> gd.recordCommanderCastFromCommandZone(player1.getId()));
            harness.addToBattlefield(player1, new HenzieToolboxTorre());
            harness.addToBattlefield(player2, new Trinisphere());
            harness.setHand(player1, List.of(new AirElemental()));
            harness.addMana(player1, ManaColor.BLUE, 2);

            assertBlitzAvailable(false);
            assertThatThrownBy(() -> harness.castCreatureWithAlternateCost(player1, 0, List.of()))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);

            harness.addMana(player1, ManaColor.COLORLESS, 1);
            assertBlitzAvailable(true);
            harness.castCreatureWithAlternateCost(player1, 0, List.of());
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        }

        private List<Card> graveyard(int cards) {
            return Stream.generate(GrizzlyBears::new).limit(cards).map(Card.class::cast).toList();
        }

        private void blitz(Runnable cast) {
            harness.castNaming(HandAlternativeCost.Source.GRANTED_BLITZ.id(), cast);
        }

        /** Whether the view and the AI's search find the first card in hand castable. */
        private void assertBlitzAvailable(boolean available) {
            harness.ensurePriority(player1);
            UUID cardId = gd.playerHands.get(player1.getId()).getFirst().getId();
            assertThat(harness.publishedGameState(player1).playableCardIndices().contains(0)).isEqualTo(available);
            assertThat(GameTestEngineContext.get().getBean(CastLegality.class).legalCasts(gd, player1.getId(),
                            gd.playerManaPools.get(player1.getId())))
                    .extracting(CastOption::cardId).satisfies(ids ->
                            assertThat(ids.contains(cardId)).isEqualTo(available));
        }
    }
}
