package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.a.AltarsReap;
import com.github.laxika.magicalvibes.cards.b.BlazingShoal;
import com.github.laxika.magicalvibes.cards.b.BogImp;
import com.github.laxika.magicalvibes.cards.c.ConspiracyUnraveler;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.d.DreamHalls;
import com.github.laxika.magicalvibes.cards.d.Drought;
import com.github.laxika.magicalvibes.cards.e.ElderDeepFiend;
import com.github.laxika.magicalvibes.cards.f.Foil;
import com.github.laxika.magicalvibes.cards.f.ForceOfWill;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.Gush;
import com.github.laxika.magicalvibes.cards.h.HamaTheBloodbender;
import com.github.laxika.magicalvibes.cards.h.HierophantBioTitan;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.HogaakArisenNecropolis;
import com.github.laxika.magicalvibes.cards.i.InspiringStatuary;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.k.KazuulsFury;
import com.github.laxika.magicalvibes.cards.m.MarchOfSwirlingMist;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.PatronOfTheNezumi;
import com.github.laxika.magicalvibes.cards.r.RuthlessDisposal;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.StalwartValkyrie;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.s.SweatworksBrawler;
import com.github.laxika.magicalvibes.cards.t.TorgaarFamineIncarnate;
import com.github.laxika.magicalvibes.cards.t.TormentingVoice;
import com.github.laxika.magicalvibes.cards.t.TyphoidRats;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A cast begun step by step from hand asks for the objects each of its costs takes (CR 601.2b, 601.2h): a single
 * sacrifice or discard, the objects of the alternative cost it pays, what it gives up to reduce its cost, a sacrifice
 * another permanent imposes, and the artifacts improvise taps.
 */
@CardUsed({AirElemental.class, AltarsReap.class, BlazingShoal.class, BogImp.class, ConspiracyUnraveler.class,
        Divination.class, DreamHalls.class, Drought.class, ElderDeepFiend.class, Foil.class, ForceOfWill.class,
        GiantSpider.class, GrizzlyBears.class, Gush.class, HamaTheBloodbender.class, HierophantBioTitan.class,
        HillGiant.class, HogaakArisenNecropolis.class, InspiringStatuary.class, Island.class, KazuulsFury.class,
        Ornithopter.class, PatronOfTheNezumi.class, RuthlessDisposal.class, Shock.class, StalwartValkyrie.class,
        Swamp.class, SweatworksBrawler.class, TorgaarFamineIncarnate.class, TormentingVoice.class, TyphoidRats.class})
@DisplayName("A cast from hand asks step by step for the objects its costs take")
class HandCostStepsTest extends BaseCardTest {

    @BeforeEach
    void playerOnesTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
    }

    private void begin(int handIndex) {
        harness.beginCast(player1, PlayCardRequest.forCard(handIndex).build());
    }

    private void beginFor(int handIndex, String alternativeCostId) {
        harness.beginCast(player1, PlayCardRequest.forCard(handIndex).build()
                .withAlternativeCostId(alternativeCostId));
    }

    private Permanent put(Card card) {
        return harness.addToBattlefieldAndReturn(player1, card);
    }

    private PendingInteraction.MultiPermanentChoice askedPermanents() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
    }

    private int fewest() {
        return ((MultiPermanentChoiceContext.CastStepCosts) askedPermanents().context()).minimum();
    }

    private List<UUID> askedCards() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).cards().stream()
                .map(Card::getId).toList();
    }

    private List<Card> hand() {
        return gd.playerHands.get(player1.getId());
    }

    private void assertCast(Card spell) {
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack.getLast().getCard().getId()).isEqualTo(spell.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    private void opponentCastsDivination() {
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new Divination()));
        harness.addMana(player2, ManaColor.BLUE, 3);
        harness.castSorcery(player2, 0);
        harness.passPriority(player2);
    }

    @Nested
    @DisplayName("Its single sacrifices and discards")
    class SingleObjects {

        @Test
        @DisplayName("A spell's one sacrifice is asked among the creatures that could pay it")
        void sacrificeIsAsked() {
            Permanent bears = put(new GrizzlyBears());
            Permanent giant = put(new HillGiant());
            put(new Swamp());
            Card reap = new AltarsReap();
            harness.setHand(player1, List.of(reap));
            harness.addMana(player1, ManaColor.BLACK, 2);

            begin(0);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                    .containsExactlyInAnyOrder(bears.getId(), giant.getId());
            harness.handlePermanentChosen(player1, bears.getId());

            assertCast(reap);
            harness.assertInGraveyard(player1, "Grizzly Bears");
            harness.assertOnBattlefield(player1, "Hill Giant");
        }

        @Test
        @DisplayName("A spell's one discard is asked among the other cards of the hand and discards the one chosen")
        void discardIsAsked() {
            Card shock = new Shock();
            Card voice = new TormentingVoice();
            Card bears = new GrizzlyBears();
            harness.setHand(player1, List.of(shock, voice, bears));
            harness.addMana(player1, ManaColor.RED, 2);

            begin(1);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class).validIndices())
                    .containsExactly(0, 2);
            harness.handleCardChosen(player1, 2);

            assertCast(voice);
            assertThat(hand()).containsExactly(shock);
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bears);
        }

        @Test
        @DisplayName("Its targets are chosen before its discard and its sacrifice, each asked in turn")
        void targetsThenDiscardThenSacrifice() {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            Permanent spider = harness.addToBattlefieldAndReturn(player2, new GiantSpider());
            Permanent bears = put(new GrizzlyBears());
            Card disposal = new RuthlessDisposal();
            Card shock = new Shock();
            harness.setHand(player1, List.of(disposal, shock));
            harness.addMana(player1, ManaColor.BLACK, 5);

            begin(0);
            harness.handlePermanentChosen(player1, giant.getId());
            harness.handlePermanentChosen(player1, spider.getId());
            harness.handleCardChosen(player1, 1);
            harness.handlePermanentChosen(player1, bears.getId());

            assertCast(disposal);
            assertThat(gd.playerGraveyards.get(player1.getId())).contains(shock);
            harness.assertInGraveyard(player1, "Grizzly Bears");
        }

        @Test
        @DisplayName("The sacrifice inside the mode chosen is asked")
        void sacrificeOfTheModeChosen() {
            Permanent giant = put(new HillGiant());
            put(new GrizzlyBears());
            Card fury = new KazuulsFury();
            harness.setHand(player1, List.of(fury));
            harness.addMana(player1, ManaColor.RED, 3);

            begin(0);
            harness.handleListChoice(player1, "Cast Kazuul's Fury");
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handlePermanentChosen(player1, giant.getId());
            assertCast(fury);
            harness.passBothPriorities();

            harness.assertLife(player2, 17);
        }

        @Test
        @DisplayName("A sacrifice nothing could pay refuses the cast and leaves the card in hand")
        void unpayableSacrificeIsRefused() {
            Card reap = new AltarsReap();
            harness.setHand(player1, List.of(reap));
            harness.addMana(player1, ManaColor.BLACK, 2);

            assertThatThrownBy(() -> begin(0)).isInstanceOf(IllegalStateException.class);

            assertThat(hand()).containsExactly(reap);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("The alternative cost it pays")
    class AlternativeCosts {

        @Test
        @DisplayName("Returning two of three Islands is asked")
        void returnedPermanentsAreAsked() {
            Permanent first = put(new Island());
            Permanent second = put(new Island());
            Permanent third = put(new Island());
            put(new Swamp());
            Card gush = new Gush();
            harness.setHand(player1, List.of(gush));

            beginFor(0, HandAlternativeCost.PRINTED_ID);

            assertThat(askedPermanents().validIds())
                    .containsExactlyInAnyOrder(first.getId(), second.getId(), third.getId());
            assertThat(fewest()).isEqualTo(2);
            harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), third.getId()));

            assertCast(gush);
            assertThat(hand()).containsExactlyInAnyOrder(first.getCard(), third.getCard());
            assertThat(gd.playerBattlefields.get(player1.getId())).contains(second).doesNotContain(first, third);
        }

        @Test
        @DisplayName("The only two Islands are returned unasked, and with one the cast is refused")
        void onlyLegalReturnIsUnasked() {
            put(new Island());
            Card gush = new Gush();
            harness.setHand(player1, List.of(gush));
            assertThatThrownBy(() -> beginFor(0, HandAlternativeCost.PRINTED_ID))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(hand()).containsExactly(gush);

            put(new Island());
            beginFor(0, HandAlternativeCost.PRINTED_ID);

            assertCast(gush);
            assertThat(hand()).hasSize(2);
        }

        @Test
        @DisplayName("The card exiled from hand is asked after the target, wherever the spell is in the hand")
        void exiledHandCardIsAsked() {
            opponentCastsDivination();
            Card firstBlue = new AirElemental();
            Card force = new ForceOfWill();
            Card red = new Shock();
            Card secondBlue = new Divination();
            harness.setHand(player1, List.of(firstBlue, force, red, secondBlue));

            beginFor(1, HandAlternativeCost.PRINTED_ID);
            harness.handlePermanentChosen(player1, gd.stack.getFirst().getCard().getId());

            assertThat(askedCards()).containsExactly(firstBlue.getId(), secondBlue.getId());
            harness.handleMultipleCardsChosen(player1, List.of(secondBlue.getId()));

            assertCast(force);
            harness.assertLife(player1, 19);
            assertThat(hand()).containsExactly(firstBlue, red);
            assertThat(gd.findExiledCard(secondBlue.getId())).isNotNull();
        }

        @Test
        @DisplayName("Choosing the card exiled for its mana value sets the spell's X")
        void exiledCardSetsX() {
            Permanent bears = put(new GrizzlyBears());
            Card shoal = new BlazingShoal();
            Card giant = new HillGiant();
            Card shock = new Shock();
            harness.setHand(player1, List.of(shoal, shock, giant));

            beginFor(0, HandAlternativeCost.PRINTED_ID);
            assertThat(askedCards()).containsExactly(shock.getId(), giant.getId());
            harness.handleMultipleCardsChosen(player1, List.of(giant.getId()));
            harness.handlePermanentChosen(player1, bears.getId());
            assertCast(shoal);
            harness.passBothPriorities();

            assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(6);
            assertThat(hand()).containsExactly(shock);
        }

        @Test
        @DisplayName("Two discards are asked one after the other, the second without the card named for the first")
        void twoDiscards() {
            opponentCastsDivination();
            Card island = new Island();
            Card otherIsland = new Island();
            Card foil = new Foil();
            Card shock = new Shock();
            harness.setHand(player1, List.of(island, foil, otherIsland, shock));

            beginFor(1, HandAlternativeCost.PRINTED_ID);
            harness.handlePermanentChosen(player1, gd.stack.getFirst().getCard().getId());
            assertThat(askedCards()).containsExactly(island.getId(), otherIsland.getId());
            harness.handleMultipleCardsChosen(player1, List.of(island.getId()));
            assertThat(askedCards()).containsExactly(otherIsland.getId(), shock.getId());
            harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));

            assertCast(foil);
            assertThat(hand()).containsExactly(otherIsland);
        }

        @Test
        @DisplayName("Emerge offers only the creatures whose mana value leaves a cost its caster could pay")
        void emergeOffersCreaturesThatMakeItPayable() {
            put(new Ornithopter());
            Permanent bears = put(new GrizzlyBears());
            Permanent giant = put(new HillGiant());
            Card fiend = new ElderDeepFiend();
            harness.setHand(player1, List.of(fiend));
            harness.addMana(player1, ManaColor.BLUE, 5);

            beginFor(0, HandAlternativeCost.PRINTED_ID);

            assertThat(askedPermanents().validIds()).containsExactlyInAnyOrder(bears.getId(), giant.getId());
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

            assertThat(gd.stack).anySatisfy(entry ->
                    assertThat(entry.getCard().getId()).isEqualTo(fiend.getId()));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            harness.assertInGraveyard(player1, "Grizzly Bears");
        }

        @Test
        @DisplayName("Offering is payable with the sacrificed permanent's mana cost taken off the total")
        void offeringReducesByManaCost() {
            Permanent rats = put(new TyphoidRats());
            Permanent otherRats = put(new TyphoidRats());
            Card patron = new PatronOfTheNezumi();
            harness.setHand(player1, List.of(patron));
            harness.addMana(player1, ManaColor.BLACK, 6);

            beginFor(0, HandAlternativeCost.PRINTED_ID);
            assertThat(askedPermanents().validIds()).containsExactlyInAnyOrder(rats.getId(), otherRats.getId());
            harness.handleMultiplePermanentsChosen(player1, List.of(rats.getId()));

            assertCast(patron);
        }

        @Test
        @DisplayName("The creature card exiled from the graveyard is asked")
        void graveyardExileIsAsked() {
            Card bears = new GrizzlyBears();
            Card shock = new Shock();
            Card giant = new HillGiant();
            harness.setGraveyard(player1, List.of(bears, shock, giant));
            Card valkyrie = new StalwartValkyrie();
            harness.setHand(player1, List.of(valkyrie));
            harness.addMana(player1, ManaColor.WHITE, 2);

            beginFor(0, HandAlternativeCost.PRINTED_ID);
            assertThat(askedCards()).containsExactly(bears.getId(), giant.getId());
            harness.handleMultipleCardsChosen(player1, List.of(giant.getId()));

            assertCast(valkyrie);
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bears, shock);
        }

        @Test
        @DisplayName("Evidence collected rather than paying the mana cost is asked by its total mana value")
        void evidenceIsAsked() {
            put(new ConspiracyUnraveler());
            List<Card> graveyard = List.of(new AirElemental(), new AirElemental(), new HillGiant());
            harness.setGraveyard(player1, graveyard);
            Card divination = new Divination();
            harness.setHand(player1, List.of(divination));

            beginFor(0, HandAlternativeCost.Source.GRANTED_COLLECT_EVIDENCE.id());
            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)
                    .minimumTotalManaValue()).isEqualTo(10);
            harness.handleMultipleCardsChosen(player1, List.of(graveyard.get(0).getId(), graveyard.get(1).getId()));

            assertCast(divination);
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(graveyard.get(2));
        }

        @Test
        @DisplayName("The card discarded rather than paying the mana cost is asked among those sharing a color")
        void grantedDiscardIsAsked() {
            put(new DreamHalls());
            Card divination = new Divination();
            Card air = new AirElemental();
            Card shock = new Shock();
            Card otherDivination = new Divination();
            harness.setHand(player1, List.of(shock, divination, air, otherDivination));

            beginFor(1, HandAlternativeCost.Source.GRANTED_DISCARD.id());
            assertThat(askedCards()).containsExactly(air.getId(), otherDivination.getId());
            harness.handleMultipleCardsChosen(player1, List.of(air.getId()));

            assertCast(divination);
            assertThat(hand()).containsExactly(shock, otherDivination);
        }

        @Test
        @DisplayName("A spell waterbent from exile asks what is tapped, at least as much as the mana leaves unpaid")
        void waterbendingFromExileIsAsked() {
            Permanent hama = put(new HamaTheBloodbender());
            Permanent bears = put(new GrizzlyBears());
            Permanent thopter = put(new Ornithopter());
            put(new Swamp()).tap();
            Card divination = new Divination();
            gd.addToExile(player2.getId(), divination, hama.getId());
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            harness.beginCast(player1, PlayCardRequest.builder().fromExileCardId(divination.getId()).build()
                    .withAlternativeCostId(HandAlternativeCost.Source.EXILE_WATERBEND.id()));
            assertThat(askedPermanents().validIds())
                    .containsExactlyInAnyOrder(hama.getId(), bears.getId(), thopter.getId());
            assertThat(fewest()).isEqualTo(2);
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId(), thopter.getId()));

            assertCast(divination);
            assertThat(bears.isTapped()).isTrue();
            assertThat(thopter.isTapped()).isTrue();
            assertThat(hama.isTapped()).isFalse();
        }
    }

    @Nested
    @DisplayName("What reduces, adds to or helps pay its cost")
    class CostChanges {

        @Test
        @DisplayName("The creatures sacrificed to reduce the cost are at least as many as the mana needs")
        void reducingSacrificesCoverTheMana() {
            Permanent bears = put(new GrizzlyBears());
            Permanent giant = put(new HillGiant());
            put(new GiantSpider());
            Card torgaar = new TorgaarFamineIncarnate();
            harness.setHand(player1, List.of(torgaar));
            harness.addMana(player1, ManaColor.BLACK, 4);

            begin(0);
            assertThat(fewest()).isEqualTo(2);
            assertThat(askedPermanents().maxCount()).isEqualTo(3);
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId(), giant.getId()));

            assertCast(torgaar);
            harness.assertOnBattlefield(player1, "Giant Spider");
        }

        @Test
        @CardUsed({MarchOfSwirlingMist.class, Island.class, GiantSpider.class, Divination.class})
        @DisplayName("X goes beyond the mana by what the hand cards exiled to reduce the cost take off")
        void xCountsTheHandCardsThatReduceTheCost() {
            put(new Island());
            put(new Island());
            Card march = new MarchOfSwirlingMist();
            Card first = new Divination();
            Card second = new Divination();
            harness.setHand(player1, List.of(march, first, second, new GiantSpider()));

            begin(0);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue())
                    .isEqualTo(5);
            harness.handleXValueChosen(player1, 2);

            assertThat(askedCards()).containsExactlyInAnyOrder(first.getId(), second.getId());
            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).minCount())
                    .isEqualTo(1);
        }

        @Test
        @DisplayName("With the mana for all of it, sacrificing to reduce the cost may be declined")
        void reducingSacrificesMayBeDeclined() {
            put(new GrizzlyBears());
            Card torgaar = new TorgaarFamineIncarnate();
            harness.setHand(player1, List.of(torgaar));
            harness.addMana(player1, ManaColor.BLACK, 8);

            begin(0);
            assertThat(fewest()).isZero();
            harness.handleMultiplePermanentsChosen(player1, List.of());

            assertCast(torgaar);
            harness.assertOnBattlefield(player1, "Grizzly Bears");
        }

        @Test
        @DisplayName("Counters are removed one at a time until the mana pays the rest, then until declined")
        void reducingCountersOneAtATime() {
            Permanent bears = put(new GrizzlyBears());
            Permanent giant = put(new HillGiant());
            bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
            giant.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
            Card titan = new HierophantBioTitan();
            harness.setHand(player1, List.of(titan));
            harness.addMana(player1, ManaColor.GREEN, 8);

            begin(0);
            assertThat(fewest()).isEqualTo(1);
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
            assertThat(fewest()).isEqualTo(1);
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
            assertThat(askedPermanents().validIds()).containsExactly(giant.getId());
            assertThat(fewest()).isZero();
            harness.handleMultiplePermanentsChosen(player1, List.of());

            assertCast(titan);
            assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
            assertThat(giant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        }

        @Test
        @DisplayName("The lands an opponent's enchantment has the spell sacrifice are asked")
        void imposedSacrificeIsAsked() {
            harness.addToBattlefield(player2, new Drought());
            Permanent first = put(new Swamp());
            Permanent second = put(new Swamp());
            Card imp = new BogImp();
            harness.setHand(player1, List.of(imp));
            harness.addMana(player1, ManaColor.BLACK, 2);

            begin(0);
            assertThat(askedPermanents().validIds()).containsExactlyInAnyOrder(first.getId(), second.getId());
            harness.handleMultiplePermanentsChosen(player1, List.of(second.getId()));

            assertCast(imp);
            assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(first);
        }

        @Test
        @DisplayName("Improvise asks for artifacts alone, up to one for each generic mana")
        void improviseAsksForArtifacts() {
            List<UUID> thopters = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                thopters.add(put(new Ornithopter()).getId());
            }
            put(new GrizzlyBears());
            Card brawler = new SweatworksBrawler();
            harness.setHand(player1, List.of(brawler));
            harness.addMana(player1, ManaColor.RED, 2);

            begin(0);
            assertThat(askedPermanents().validIds()).containsExactlyInAnyOrderElementsOf(thopters);
            assertThat(askedPermanents().maxCount()).isEqualTo(3);
            assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, thopters.subList(0, 1)))
                    .isInstanceOf(IllegalStateException.class);
            harness.handleMultiplePermanentsChosen(player1, thopters.subList(0, 2));

            assertCast(brawler);
        }

        @Test
        @DisplayName("Improvise a permanent gives the spell taps artifacts too, that permanent among them")
        void grantedImprovise() {
            Permanent statuary = put(new InspiringStatuary());
            Card divination = new Divination();
            harness.setHand(player1, List.of(divination));
            harness.addMana(player1, ManaColor.BLUE, 2);

            begin(0);

            assertCast(divination);
            assertThat(statuary.isTapped()).isTrue();
        }

        @Test
        @DisplayName("A spell mana can't pay for is cast with creatures tapped and no card delved")
        void convokeCountsForTheFewestDelved() {
            List<UUID> tapped = new ArrayList<>();
            for (int i = 0; i < 7; i++) {
                tapped.add(put(new BogImp()).getId());
            }
            harness.setGraveyard(player1, List.of(new Shock(), new Shock()));
            Card hogaak = new HogaakArisenNecropolis();
            harness.setHand(player1, List.of(hogaak));

            begin(0);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).minCount())
                    .isZero();
            harness.handleMultipleCardsChosen(player1, List.of());

            assertCast(hogaak);
            assertThat(gd.playerBattlefields.get(player1.getId())).allMatch(Permanent::isTapped);
            assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        }
    }
}
