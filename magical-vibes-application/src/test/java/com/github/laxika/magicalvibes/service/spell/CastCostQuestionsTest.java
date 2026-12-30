package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.cards.CardPrinting;
import com.github.laxika.magicalvibes.cards.CardScanner;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.cards.c.CollectiveEffort;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.CastingOption;
import com.github.laxika.magicalvibes.cards.a.ALittleChat;
import com.github.laxika.magicalvibes.cards.b.BurnAtTheStake;
import com.github.laxika.magicalvibes.cards.c.ChampionOfTheClachan;
import com.github.laxika.magicalvibes.cards.c.ChordOfCalling;
import com.github.laxika.magicalvibes.cards.c.CloseEncounter;
import com.github.laxika.magicalvibes.cards.d.Drought;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HogaakArisenNecropolis;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.MarchOfSwirlingMist;
import com.github.laxika.magicalvibes.cards.p.PhyrexianTribute;
import com.github.laxika.magicalvibes.cards.s.SkaabRuinator;
import com.github.laxika.magicalvibes.cards.s.SorinsThirst;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.TorgaarFamineIncarnate;
import com.github.laxika.magicalvibes.cards.t.TreasureCruise;
import com.github.laxika.magicalvibes.cards.v.Vivisection;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CantBeChosenEffect;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The candidates and bounds of each cost of a cast, as the cast session asks them and as
 * {@link CastingCostService#costCandidates} answers them before a cast ({@link CastCostQuestions}), and the legal hand
 * casts {@link GameActionAvailabilityService#legalHandCasts} lists: pure reads of the game.
 */
@CardUsed({Vivisection.class, PhyrexianTribute.class, BurnAtTheStake.class, MarchOfSwirlingMist.class,
        SkaabRuinator.class, TreasureCruise.class, ChordOfCalling.class, Drought.class, SorinsThirst.class,
        TorgaarFamineIncarnate.class, GrizzlyBears.class, Swamp.class, Island.class, ALittleChat.class,
        CloseEncounter.class, ChampionOfTheClachan.class})
@DisplayName("Cast cost questions")
class CastCostQuestionsTest extends BaseCardTest {

    private static final CastCosts.CastChoices PLAIN = new CastCosts.CastChoices(null, CastSource.OWN_HAND, false, false);

    @BeforeEach
    void mainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private CastingCostService castingCostService() {
        return GameTestEngineContext.get().getBean(CastingCostService.class);
    }

    private CastCostQuestions questions() {
        return GameTestEngineContext.get().getBean(CastCostQuestions.class);
    }

    private Card inHand(Card card) {
        harness.setHand(player1, List.of(card));
        return card;
    }

    private UUID permanent(Card card) {
        return harness.addToBattlefieldAndReturn(player1, card).getId();
    }

    private UUID unchoosable(Card card) {
        card.addStaticEffect(new CantBeChosenEffect());
        return harness.addToBattlefieldAndReturn(player1, card).getId();
    }

    private List<CostCandidates> candidates(Card card, int xValue) {
        return castingCostService().costCandidates(gd, player1.getId(), card.getId(), PLAIN, xValue);
    }

    private CostCandidates only(Card card, int xValue) {
        List<CostCandidates> all = candidates(card, xValue);
        assertThat(all).hasSize(1);
        return all.getFirst();
    }

    @Nested
    @DisplayName("Permanents a cost takes")
    class Permanents {

        @Test
        @DisplayName("A single sacrifice offers only the creatures that may be chosen, exactly one of them")
        void singleSacrificeSkipsUnchoosableCreatures() {
            Card vivisection = inHand(new Vivisection());
            UUID bears = permanent(new GrizzlyBears());
            unchoosable(new GrizzlyBears());

            CostCandidates sacrifice = only(vivisection, 0);

            assertThat(sacrifice.action()).isEqualTo(CostAction.SACRIFICE);
            assertThat(sacrifice.key()).isEqualTo(CostKey.additional(0));
            assertThat(sacrifice.permanents()).containsExactly(bears);
            assertThat(sacrifice.minimum()).isEqualTo(1);
            assertThat(sacrifice.maximum()).isEqualTo(1);
        }

        @Test
        @CardUsed({CollectiveEffort.class, GrizzlyBears.class})
        @DisplayName("Escalate taps nothing while the modes aren't chosen, and a creature for each mode beyond the first")
        void escalateTapsForTheModesChosen() {
            Card effort = inHand(new CollectiveEffort());
            UUID bears = permanent(new GrizzlyBears());
            CastCosts.PayableCost escalate = castingCostService().additionalCostParts(gd, player1.getId(), effort)
                    .getFirst();
            CastRequest open = CastRequest.builder().openSteps(EnumSet.of(CastStep.MODES)).build();
            CastRequest oneMode = CastRequest.builder()
                    .xValue(ChooseOneEffect.encodeModeSelection(1, 3, new int[]{2})).build();
            CastRequest twoModes = CastRequest.builder()
                    .xValue(ChooseOneEffect.encodeModeSelection(1, 3, new int[]{1, 2})).build();

            assertThat(castingCostService().costCandidates(gd, player1.getId(), effort, Zone.HAND, open, escalate))
                    .isNull();
            assertThat(castingCostService().costCandidates(gd, player1.getId(), effort, Zone.HAND, oneMode, escalate))
                    .isNull();
            CostCandidates tapped = castingCostService().costCandidates(gd, player1.getId(), effort, Zone.HAND,
                    twoModes, escalate);
            assertThat(tapped.action()).isEqualTo(CostAction.TAP);
            assertThat(tapped.permanents()).containsExactly(bears);
            assertThat(tapped.minimum()).isEqualTo(1);
            assertThat(tapped.maximum()).isEqualTo(1);
        }

        @Test
        @DisplayName("A sacrifice of two creatures takes exactly two of those that may be chosen")
        void fixedSacrificeTakesItsCount() {
            Card tribute = inHand(new PhyrexianTribute());
            UUID first = permanent(new GrizzlyBears());
            UUID second = permanent(new GrizzlyBears());
            unchoosable(new GrizzlyBears());

            CostCandidates sacrifice = only(tribute, 0);

            assertThat(sacrifice.permanents()).containsExactly(first, second);
            assertThat(sacrifice.minimum()).isEqualTo(2);
            assertThat(sacrifice.maximum()).isEqualTo(2);
        }

        @Test
        @DisplayName("Tapping any number of creatures offers the untapped ones, none to all")
        void tapAnyNumberOffersUntappedCreatures() {
            Card burn = inHand(new BurnAtTheStake());
            UUID untapped = permanent(new GrizzlyBears());
            harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).tap();

            CostCandidates tap = only(burn, 0);

            assertThat(tap.action()).isEqualTo(CostAction.TAP);
            assertThat(tap.permanents()).containsExactly(untapped);
            assertThat(tap.minimum()).isZero();
            assertThat(tap.maximum()).isEqualTo(Integer.MAX_VALUE);
        }

        @Test
        @DisplayName("A sacrifice a permanent imposes (Drought) offers the Swamps that may be chosen, one per black symbol")
        void imposedSacrificeSkipsUnchoosableSwamps() {
            Card thirst = inHand(new SorinsThirst());
            harness.addToBattlefield(player2, new Drought());
            UUID first = permanent(new Swamp());
            UUID second = permanent(new Swamp());
            unchoosable(new Swamp());

            CostCandidates imposed = only(thirst, 0);

            assertThat(imposed.key()).isEqualTo(CastCosts.IMPOSED_SACRIFICE);
            assertThat(imposed.permanents()).containsExactly(first, second);
            assertThat(imposed.minimum()).isEqualTo(2);
            assertThat(imposed.maximum()).isEqualTo(2);
        }

        @Test
        @DisplayName("A cast's payable costs list the sacrifice a permanent imposes (Drought) beside the spell's own costs")
        void payableCostsListTheImposedSacrifice() {
            harness.addToBattlefield(player2, new Drought());
            Card thirst = inHand(new SorinsThirst());

            assertThat(harness.getCastingCostService().payableCosts(gd, player1.getId(), thirst, PLAIN))
                    .filteredOn(cost -> cost.key().equals(CastCosts.IMPOSED_SACRIFICE))
                    .singleElement().satisfies(cost -> {
                        assertThat(cost.action()).isEqualTo(CostAction.SACRIFICE);
                        assertThat(cost.count()).isEqualTo(2);
                    });
            assertThat(harness.getCastingCostService().payableCosts(gd, player1.getId(), null, PLAIN)).isEmpty();
        }

        @Test
        @DisplayName("Sacrificing creatures to reduce a cost the mana pays offers any number that may be chosen")
        void reductionSacrificeOffersAnyNumber() {
            Card torgaar = inHand(new TorgaarFamineIncarnate());
            harness.addMana(player1, ManaColor.BLACK, 8);
            UUID bears = permanent(new GrizzlyBears());
            unchoosable(new GrizzlyBears());

            CostCandidates reduction = only(torgaar, 0);

            assertThat(reduction.action()).isEqualTo(CostAction.SACRIFICE);
            assertThat(reduction.permanents()).containsExactly(bears);
            assertThat(reduction.minimum()).isZero();
            assertThat(reduction.maximum()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Objects a cost chooses")
    class Choices {

        @Test
        @DisplayName("Casualty may sacrifice one creature of at least its power that may be chosen, or none")
        void casualtyIsOptionalAndFiltersPower() {
            Card chat = inHand(new ALittleChat());
            UUID bears = permanent(new GrizzlyBears());
            unchoosable(new GrizzlyBears());

            CostCandidates casualty = only(chat, 0);

            assertThat(casualty.action()).isEqualTo(CostAction.SACRIFICE);
            assertThat(casualty.permanents()).containsExactly(bears);
            assertThat(casualty.minimum()).isZero();
            assertThat(casualty.maximum()).isEqualTo(1);
        }

        @Test
        @DisplayName("A cost that chooses a creature without taking it is offered as a choice of one creature")
        void chosenCreatureIsAChoiceOfOne() {
            Card encounter = inHand(new CloseEncounter());
            UUID bears = permanent(new GrizzlyBears());
            unchoosable(new GrizzlyBears());

            CostCandidates chosen = only(encounter, 0);

            assertThat(chosen.key()).isEqualTo(CostKey.additional(0));
            assertThat(chosen.permanents()).containsExactly(bears);
            assertThat(chosen.exiledCards()).isEmpty();
            assertThat(chosen.minimum()).isEqualTo(1);
            assertThat(chosen.maximum()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Cards a cost takes")
    class Cards {

        @Test
        @DisplayName("Exiling three creature cards from the graveyard offers only the creature cards, exactly three")
        void graveyardExileOffersMatchingCards() {
            Card skaab = inHand(new SkaabRuinator());
            Card first = new GrizzlyBears();
            Card second = new GrizzlyBears();
            Card third = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(first, new Island(), second, third));

            CostCandidates exile = only(skaab, 0);

            assertThat(exile.cardZone()).isEqualTo(Zone.GRAVEYARD);
            assertThat(exile.cards()).containsExactly(first, second, third);
            assertThat(exile.minimum()).isEqualTo(3);
            assertThat(exile.maximum()).isEqualTo(3);
        }

        @Test
        @DisplayName("Exiling blue cards from hand to reduce the cost takes at least as many as the mana leaves unpaid")
        void handExileTakesTheFewestTheManaNeeds() {
            Card march = new MarchOfSwirlingMist();
            Card otherMarch = new MarchOfSwirlingMist();
            harness.setHand(player1, List.of(march, otherMarch, new GrizzlyBears()));
            harness.addMana(player1, ManaColor.BLUE, 2);

            // X 2 makes {2}{U}: two blue mana leave {1} unpaid, one exiled card's {2} pays it.
            CostCandidates exile = only(march, 2);

            assertThat(exile.action()).isEqualTo(CostAction.EXILE_FROM_HAND);
            assertThat(exile.cardZone()).isEqualTo(Zone.HAND);
            assertThat(exile.cards()).containsExactly(otherMarch);
            assertThat(exile.minimum()).isEqualTo(1);
            assertThat(exile.maximum()).isEqualTo(Integer.MAX_VALUE);
        }

        @Test
        @DisplayName("A behold-and-exile cost offers the other hand cards of its type, not the spell being cast")
        void beholdDoesNotOfferTheSpellItself() {
            Card champion = new ChampionOfTheClachan();
            Card otherChampion = new ChampionOfTheClachan();
            harness.setHand(player1, List.of(champion, otherChampion, new GrizzlyBears()));

            assertThat(only(champion, 0).cards()).containsExactly(otherChampion);
        }

        @Test
        @DisplayName("Delve takes at least the cards the mana can't pay for, at most one per generic mana")
        void delveBoundsFollowTheMana() {
            Card cruise = inHand(new TreasureCruise());
            List<Card> graveyard = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                graveyard.add(new GrizzlyBears());
            }
            harness.setGraveyard(player1, graveyard);
            harness.addMana(player1, ManaColor.BLUE, 2);

            // {7}{U} with two blue mana: one pays {U}, one pays {1}, six cards pay the rest.
            CostCandidates delve = only(cruise, 0);

            assertThat(delve.cards()).hasSize(8);
            assertThat(delve.minimum()).isEqualTo(6);
            assertThat(delve.maximum()).isEqualTo(7);
        }
    }

    @Nested
    @DisplayName("Convoke")
    class Convoke {

        @Test
        @DisplayName("Offers the untapped creatures that may be chosen, with the fewest that pay the cost beside the mana")
        void offersChoosableCreaturesAndTheFewest() {
            Card chord = inHand(new ChordOfCalling());
            UUID first = permanent(new GrizzlyBears());
            UUID second = permanent(new GrizzlyBears());
            UUID third = permanent(new GrizzlyBears());
            unchoosable(new GrizzlyBears());
            harness.addMana(player1, ManaColor.GREEN, 1);

            CastCostQuestions.ConvokeCandidates convoke = castingCostService().convokeCandidates(gd,
                    player1.getId(), chord.getId(), PLAIN, 0);

            // {G}{G}{G} with one green mana: two green creatures pay the rest.
            assertThat(convoke.candidates()).containsExactly(first, second, third);
            assertThat(convoke.minimum()).isEqualTo(2);
            assertThat(convoke.maximum()).isEqualTo(3);
            assertThat(convoke.fewest()).hasSize(2).isSubsetOf(first, second, third);
        }

        @Test
        @CardUsed({HogaakArisenNecropolis.class, GrizzlyBears.class})
        @DisplayName("Convoke pays only what the cards already chosen for delve leave of the total cost")
        void convokePaysWhatDelveLeaves() {
            Card hogaak = inHand(new HogaakArisenNecropolis());
            harness.setGraveyard(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                    new GrizzlyBears()));
            for (int i = 0; i < 4; i++) {
                permanent(new GrizzlyBears());
            }
            CastRequest delving = CastRequest.builder()
                    .pay(CostPayment.graveyardCards(CostKey.additional(0), List.of(0, 1, 2, 3))).build();

            CastCostQuestions.ConvokeCandidates convoke = questions().convoke(gd, player1.getId(),
                    new CastCostQuestions.Cast(Zone.HAND, hogaak, hogaak, delving, true, null, null), false);

            assertThat(convoke.candidates()).hasSize(4);
            assertThat(convoke.minimum()).isEqualTo(3);
            assertThat(convoke.maximum()).isEqualTo(3);
        }

        @Test
        @DisplayName("A spell without convoke has no creatures to tap for it")
        void noConvokeWithoutTheKeyword() {
            Card cruise = inHand(new TreasureCruise());
            permanent(new GrizzlyBears());

            assertThat(castingCostService().convokeCandidates(gd, player1.getId(), cruise.getId(), PLAIN, 0))
                    .isNull();
        }
    }

    @Nested
    @DisplayName("Reading the game")
    class PureRead {

        @Test
        @DisplayName("Asking a cast's cost candidates and legal hand casts changes nothing in the game")
        void writesNothing() {
            Card vivisection = inHand(new Vivisection());
            permanent(new GrizzlyBears());
            harness.addMana(player1, ManaColor.BLUE, 4);
            String before = snapshot();

            castingCostService().costCandidates(gd, player1.getId(), vivisection.getId(), PLAIN, 0);
            castingCostService().convokeCandidates(gd, player1.getId(), vivisection.getId(), PLAIN, 0);
            GameTestEngineContext.get().getBean(GameActionAvailabilityService.class).legalHandCasts(gd,
                    player1.getId(), player1.getId(), gd.playerManaPools.get(player1.getId()));

            assertThat(snapshot()).isEqualTo(before);
        }

        @Test
        @DisplayName("A card in no zone it could be cast from can't be asked about")
        void cardOutsideACastZoneIsRefused() {
            UUID nowhere = UUID.randomUUID();

            assertThatThrownBy(() -> castingCostService().costCandidates(gd, player1.getId(), nowhere, PLAIN, 0))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Legal hand casts list the castable card of the hand and not the one its mana can't pay")
        void legalHandCastsListCastableCards() {
            Card affordable = new GrizzlyBears();
            harness.setHand(player1, List.of(affordable, new TreasureCruise()));
            harness.addMana(player1, ManaColor.GREEN, 2);

            List<CastOption> casts = GameTestEngineContext.get().getBean(GameActionAvailabilityService.class)
                    .legalHandCasts(gd, player1.getId(), player1.getId(), gd.playerManaPools.get(player1.getId()));

            assertThat(casts).singleElement().satisfies(option -> {
                assertThat(option.cardId()).isEqualTo(affordable.getId());
                assertThat(option.zone()).isEqualTo(Zone.HAND);
                assertThat(option.landPlay()).isFalse();
            });
        }

        private String snapshot() {
            UUID id = player1.getId();
            return gd.playerHands.get(id).stream().map(Card::getId).toList() + "|"
                    + gd.playerGraveyards.get(id).stream().map(Card::getId).toList() + "|"
                    + gd.playerBattlefields.get(id).stream().map(p -> p.getId() + ":" + p.isTapped()).toList() + "|"
                    + gd.playerManaPools.get(id).getTotalAllMana() + "|" + gd.interaction.isAwaitingInput() + "|"
                    + gd.interaction.activeInteraction() + "|" + gd.stack.size() + "|" + gd.gameLog.size()
                    + "|" + gd.exiledCards.size();
        }
    }

    @Nested
    @DisplayName("The questions the cast session asks")
    class Session {

        @Test
        @DisplayName("A part with no object to name has no candidates")
        void manaOnlyCastHasNoCandidates() {
            Card cruise = inHand(new TreasureCruise());

            CastCostQuestions.Cast cast = new CastCostQuestions.Cast(Zone.HAND, cruise, cruise,
                    CastRequest.forCard(cruise.getId()).build(), true, null, null);

            assertThat(questions().costChoices(gd, player1.getId(), cast)).isEmpty();
            assertThat(questions().delve(gd, player1.getId(), cast, CostKey.additional(0))).isNull();
        }
    }

    @Test
    @DisplayName("Every additional, optional and alternative cost of every card can be asked for")
    void everyCastCostHasAQuestion() {
        Set<Class<?>> seen = new HashSet<>();
        Set<String> unasked = new TreeSet<>();
        CardScanner.scan().values().stream().flatMap(Collection::stream).map(CardPrinting::factory)
                .forEach(factory -> {
                    Card card = factory.get();
                    if (seen.add(card.getClass())) {
                        askEveryCost(card, unasked);
                    }
                });
        assertThat(unasked).as("a cost record whose handler has no question(...)").isEmpty();
    }

    private void askEveryCost(Card card, Set<String> unasked) {
        List<CastCosts.PayableCost> parts = new ArrayList<>(
                CastCosts.additionalCostParts(card.getCastingCosts(), card));
        for (CastingOption option : card.getCastingOptions()) {
            parts.addAll(CastCosts.parts(option.costs()));
        }
        List<String> repeated = card.getCastingCosts().stream()
                .filter(RepeatableAdditionalManaCost.class::isInstance).map(RepeatableAdditionalManaCost.class::cast)
                .flatMap(cost -> cost.paymentOptions().stream()).map(option -> option.manaCost()).toList();
        parts.addAll(GameTestEngineContext.get().getBean(CastCosts.class)
                .optionalCosts(gd, card, true, true, repeated));
        for (CastCosts.PayableCost part : parts) {
            try {
                castingCostService().costCandidates(gd, player1.getId(), card, Zone.HAND,
                        CastRequest.forCard(card.getId())
                                .openSteps(EnumSet.of(CastStep.MODES)).repeatedAdditionalCosts(repeated).build(), part);
            } catch (IllegalStateException e) {
                unasked.add(card.getClass().getSimpleName() + ": " + e.getMessage());
            }
        }
    }
}
