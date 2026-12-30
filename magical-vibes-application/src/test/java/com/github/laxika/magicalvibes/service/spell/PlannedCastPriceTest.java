package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.cards.t.TerrorOfThePeaks;
import com.github.laxika.magicalvibes.cards.b.BitterTriumph;
import com.github.laxika.magicalvibes.cards.b.BondOfAgony;
import com.github.laxika.magicalvibes.cards.a.AgadeemsAwakening;
import com.github.laxika.magicalvibes.cards.a.AncestralVision;
import com.github.laxika.magicalvibes.cards.a.ArcLightning;
import com.github.laxika.magicalvibes.cards.b.BiteDownOnCrime;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.d.DeathsDuet;
import com.github.laxika.magicalvibes.cards.d.DrainLife;
import com.github.laxika.magicalvibes.cards.f.FenHauler;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.cards.g.GlassworksShatteredYard;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IcefallRegent;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.k.Kianne;
import com.github.laxika.magicalvibes.cards.k.KrrikSonOfYawgmoth;
import com.github.laxika.magicalvibes.cards.m.MarchOfSwirlingMist;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMultitudes;
import com.github.laxika.magicalvibes.cards.m.Mulldrifter;
import com.github.laxika.magicalvibes.cards.n.NeverReturn;
import com.github.laxika.magicalvibes.cards.r.RatsFeast;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SnuffOut;
import com.github.laxika.magicalvibes.cards.s.SorinsThirst;
import com.github.laxika.magicalvibes.cards.s.StokeTheFlames;
import com.github.laxika.magicalvibes.cards.s.SufferThePast;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.ThreeStepsAhead;
import com.github.laxika.magicalvibes.cards.t.TreasureCruise;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.cast.CastCandidate;
import com.github.laxika.magicalvibes.service.cast.CastLegality;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What a player who plans a whole cast before beginning it asks about its price: whether given mana pays it as planned
 * ({@link CastingCostService#castPayable}), the least mana it could take
 * ({@link CastingCostService#leastPayment}), the greatest X it could announce ({@link CastingCostService#greatestX}) and
 * whether it can be cast without naming an alternative cost ({@link CastLegality#castableNamingNoCost}).
 */
@CardUsed({AgadeemsAwakening.class, AncestralVision.class, ArcLightning.class, BiteDownOnCrime.class, Blaze.class, BonecrusherGiant.class, DeathsDuet.class,
        DrainLife.class, FenHauler.class, FireIce.class,
        GrizzlyBears.class, IcefallRegent.class, Island.class, Kianne.class, KrrikSonOfYawgmoth.class, MarchOfSwirlingMist.class,
        MarchOfTheMultitudes.class, StokeTheFlames.class,
        Mulldrifter.class, RatsFeast.class, Shock.class, SorinsThirst.class, SufferThePast.class, ThreeStepsAhead.class,
        TreasureCruise.class})
@DisplayName("The price of a planned cast")
class PlannedCastPriceTest extends BaseCardTest {

    @BeforeEach
    void mainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private static CastingCostService costs() {
        return GameTestEngineContext.get().getBean(CastingCostService.class);
    }

    private static ManaPool mana(ManaColor color, int amount) {
        ManaPool pool = new ManaPool();
        pool.add(color, amount);
        return pool;
    }

    private Card inHand(Card card, Card... others) {
        List<Card> hand = new ArrayList<>(List.of(others));
        hand.addFirst(card);
        harness.setHand(player1, hand);
        return card;
    }

    private boolean payable(Card card, CastRequest.Builder request, ManaPool pool) {
        return costs().castPayable(gd, player1.getId(), card, Zone.HAND, request.build(), null, pool);
    }

    @Nested
    @DisplayName("Whether given mana pays it")
    class Payable {

        @Test
        @DisplayName("Counts what the planned target adds to the cost")
        void targetTax() {
            Card shock = inHand(new Shock());
            UUID regent = harness.addToBattlefieldAndReturn(player2, new IcefallRegent()).getId();
            UUID bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()).getId();

            assertThat(payable(shock, CastRequest.builder().targetId(bears), mana(ManaColor.RED, 1))).isTrue();
            assertThat(payable(shock, CastRequest.builder().targetId(regent), mana(ManaColor.RED, 2))).isFalse();
            assertThat(payable(shock, CastRequest.builder().targetId(regent), mana(ManaColor.RED, 3))).isTrue();
        }

        @Test
        @DisplayName("Counts what the targets its damage is divided among add to the cost")
        void dividedDamageTax() {
            Card volley = inHand(new ArcLightning());
            UUID regent = harness.addToBattlefieldAndReturn(player2, new IcefallRegent()).getId();
            UUID bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()).getId();

            assertThat(payable(volley, CastRequest.builder().damageAssignments(Map.of(bears, 3)),
                    mana(ManaColor.RED, 3))).isTrue();
            assertThat(payable(volley, CastRequest.builder().damageAssignments(Map.of(bears, 1, regent, 2)),
                    mana(ManaColor.RED, 4))).isFalse();
            assertThat(payable(volley, CastRequest.builder().damageAssignments(Map.of(bears, 1, regent, 2)),
                    mana(ManaColor.RED, 5))).isTrue();
        }

        @Test
        @CardUsed({Shock.class, GrizzlyBears.class, TerrorOfThePeaks.class})
        @DisplayName("Needs the life the planned target costs, all of it but no more")
        void targetLifeTax() {
            Card shock = inHand(new Shock());
            UUID terror = harness.addToBattlefieldAndReturn(player2, new TerrorOfThePeaks()).getId();
            UUID bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()).getId();

            harness.setLife(player1, 2);
            assertThat(payable(shock, CastRequest.builder().targetId(terror), mana(ManaColor.RED, 1))).isFalse();
            assertThat(payable(shock, CastRequest.builder().targetId(bears), mana(ManaColor.RED, 1))).isTrue();
            harness.setLife(player1, 3);
            assertThat(payable(shock, CastRequest.builder().targetId(terror), mana(ManaColor.RED, 1))).isTrue();
        }

        @Test
        @CardUsed({ArcLightning.class, GrizzlyBears.class, TerrorOfThePeaks.class})
        @DisplayName("Needs the life a target its damage is divided among costs")
        void dividedDamageLifeTax() {
            Card volley = inHand(new ArcLightning());
            UUID terror = harness.addToBattlefieldAndReturn(player2, new TerrorOfThePeaks()).getId();
            UUID bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()).getId();
            CastRequest.Builder divided = CastRequest.builder().damageAssignments(Map.of(bears, 1, terror, 2));

            harness.setLife(player1, 2);
            assertThat(payable(volley, divided, mana(ManaColor.RED, 3))).isFalse();
            harness.setLife(player1, 3);
            assertThat(payable(volley, divided, mana(ManaColor.RED, 3))).isTrue();
        }

        @Test
        @CardUsed({BitterTriumph.class, TerrorOfThePeaks.class})
        @DisplayName("Needs the life of its additional cost and that of its target together")
        void additionalLifeCostBesideTargetLifeTax() {
            Card triumph = inHand(new BitterTriumph());
            UUID terror = harness.addToBattlefieldAndReturn(player2, new TerrorOfThePeaks()).getId();

            harness.setLife(player1, 5);
            assertThat(payable(triumph, CastRequest.builder().targetId(terror), mana(ManaColor.BLACK, 2))).isFalse();
            harness.setLife(player1, 6);
            assertThat(payable(triumph, CastRequest.builder().targetId(terror), mana(ManaColor.BLACK, 2))).isTrue();
        }

        @Test
        @DisplayName("Counts the mana the planned modes of a spree spell cost")
        void spreeModes() {
            Card steps = inHand(new ThreeStepsAhead());
            ChooseOneEffect modal = steps.getSpellEffects().stream().filter(ChooseOneEffect.class::isInstance)
                    .map(ChooseOneEffect.class::cast).findFirst().orElseThrow();
            CastRequest.Builder draw = CastRequest.builder()
                    .xValue(modal.encodingOf(List.of(2)).orElseThrow());

            assertThat(payable(steps, draw, mana(ManaColor.BLUE, 2))).isFalse();
            assertThat(payable(steps, draw, mana(ManaColor.BLUE, 3))).isTrue();
        }

        @Test
        @DisplayName("Pays only the half of a split card its mode chose")
        void splitHalf() {
            Card fireIce = inHand(new FireIce());

            assertThat(payable(fireIce, CastRequest.builder().xValue(0), mana(ManaColor.RED, 2))).isTrue();
            assertThat(payable(fireIce, CastRequest.builder().xValue(1), mana(ManaColor.RED, 2))).isFalse();
            assertThat(payable(fireIce, CastRequest.builder().xValue(1), mana(ManaColor.BLUE, 2))).isTrue();
        }

        @Test
        @DisplayName("The face a modal double-faced card's mode chooses is what is paid for, a land for nothing")
        void faceAModeChooses() {
            Card awakening = inHand(new AgadeemsAwakening());
            assertThat(payable(awakening, CastRequest.builder().xValue(1), new ManaPool())).isTrue();
            assertThat(payable(awakening, CastRequest.builder().xValue(0), new ManaPool())).isFalse();

            Card kianne = inHand(new Kianne());
            assertThat(payable(kianne, CastRequest.builder().xValue(0), mana(ManaColor.GREEN, 3))).isTrue();
            assertThat(payable(kianne, CastRequest.builder().xValue(1), mana(ManaColor.GREEN, 4))).isFalse();
            assertThat(payable(kianne, CastRequest.builder().xValue(1), mana(ManaColor.BLUE, 4))).isTrue();
        }

        @Test
        @DisplayName("Counts the reduction for evidence its caster could collect")
        void evidence() {
            Card bite = inHand(new BiteDownOnCrime());
            assertThat(payable(bite, CastRequest.builder(), mana(ManaColor.GREEN, 2))).isFalse();

            harness.setGraveyard(player1, List.of(new Mulldrifter(), new Shock()));
            assertThat(payable(bite, CastRequest.builder(), mana(ManaColor.GREEN, 2))).isTrue();
        }

        @Test
        @DisplayName("Counts the graveyard cards delve could exile")
        void delve() {
            Card cruise = inHand(new TreasureCruise());
            harness.setGraveyard(player1, List.of(new Island(), new Island(), new Island()));

            assertThat(payable(cruise, CastRequest.builder(), mana(ManaColor.BLUE, 4))).isFalse();
            assertThat(payable(cruise, CastRequest.builder(), mana(ManaColor.BLUE, 5))).isTrue();
        }

        @Test
        @DisplayName("Counts the life K'rrik lets its controller pay instead of black mana")
        void lifeForBlackMana() {
            Card thirst = inHand(new SorinsThirst());

            assertThat(payable(thirst, CastRequest.builder(), new ManaPool())).isFalse();
            harness.addToBattlefield(player1, new KrrikSonOfYawgmoth());
            assertThat(payable(thirst, CastRequest.builder(), new ManaPool())).isTrue();
        }

        @Test
        @DisplayName("Never pays for a card without a mana cost")
        void noManaCost() {
            Card vision = inHand(new AncestralVision());

            assertThat(payable(vision, CastRequest.builder(), mana(ManaColor.BLUE, 9))).isFalse();
        }

        @Test
        @DisplayName("Judges the alternative cost named instead of the mana cost, with what the target adds")
        void alternativeCost() {
            Card mulldrifter = inHand(new Mulldrifter());
            HandAlternativeCost evoke = gqs.castGrants().handAlternativeCosts(gd, player1.getId(), mulldrifter, null).getFirst();
            assertThat(payableFor(mulldrifter, evoke, mana(ManaColor.BLUE, 3))).isTrue();
            assertThat(payableFor(mulldrifter, evoke, mana(ManaColor.BLUE, 2))).isFalse();
            assertThat(payableFor(mulldrifter, null, mana(ManaColor.BLUE, 4))).isFalse();
        }
    }

    private boolean payableFor(Card card, HandAlternativeCost alternative, ManaPool pool) {
        return costs().castPayable(gd, player1.getId(), card, Zone.HAND, CastRequest.builder().build(), alternative,
                pool);
    }

    @Nested
    @DisplayName("The least mana the cast could take")
    class LeastPayment {

        private CastCostQuestions.LeastPayment owed(Card card, CastRequest.Builder request) {
            return costs().leastPayment(gd, player1.getId(), card, Zone.HAND, request.build(), null);
        }

        private int generic(CastCostQuestions.LeastPayment owed) {
            return owed.mana().getGenericCost() + owed.additionalGeneric();
        }

        @Test
        @DisplayName("Names no permanents to tap for a spell with neither convoke nor improvise")
        void neither() {
            CastCostQuestions.LeastPayment shock = owed(inHand(new Shock()), CastRequest.builder());

            assertThat(shock.keywords()).isEmpty();
            assertThat(shock.mana().getColoredCosts()).containsEntry(ManaColor.RED, 1);
            assertThat(generic(shock)).isZero();
        }

        @Test
        @DisplayName("The total cost, with what the planned target adds")
        void totalCost() {
            Card stoke = inHand(new StokeTheFlames());
            UUID regent = harness.addToBattlefieldAndReturn(player2, new IcefallRegent()).getId();

            CastCostQuestions.LeastPayment atPlayer = owed(stoke, CastRequest.builder().targetId(player2.getId()));
            assertThat(atPlayer.keywords()).containsExactly(Keyword.CONVOKE);
            assertThat(generic(atPlayer)).isEqualTo(2);
            assertThat(atPlayer.mana().getColoredCosts()).containsEntry(ManaColor.RED, 2);
            assertThat(generic(owed(stoke, CastRequest.builder().targetId(regent)))).isEqualTo(4);
        }

        @Test
        @DisplayName("The announced X as generic mana, told apart only for a cost with {X}")
        void announcedX() {
            Card march = inHand(new MarchOfTheMultitudes());

            assertThat(generic(owed(march, CastRequest.builder().xValue(3)))).isEqualTo(3);
            assertThat(owed(march, CastRequest.builder().xValue(3)).x()).isEqualTo(3);
            assertThat(owed(inHand(new Shock()), CastRequest.builder().xValue(3)).x()).isZero();
        }

        @Test
        @CardUsed({NeverReturn.class})
        @DisplayName("Is spent on an aftermath card's first half alone when it is cast from hand")
        void spentOnTheFirstHalfOfAnAftermathCard() {
            var owed = owed(inHand(new NeverReturn()), CastRequest.builder());

            assertThat(owed.spell().getName()).isEqualTo("Never");
            assertThat(gd.manaValueOf(owed.spell())).isEqualTo(owed.mana().getManaValue()).isEqualTo(3);
        }

        @Test
        @DisplayName("Is spent on the half of a split card or Room its mode chose, with only that half's mana value")
        void spentOnTheHalfChosen() {
            for (Card card : List.of(new FireIce(), new GlassworksShatteredYard())) {
                inHand(card);
                for (int mode = 0; mode < 2; mode++) {
                    var owed = costs().leastPayment(gd, player1.getId(), card, Zone.HAND,
                            CastRequest.builder().xValue(mode).build(), null);

                    assertThat(owed.spell().getName()).isEqualTo(card.getName().split(" // ")[mode]);
                    assertThat(gd.manaValueOf(owed.spell())).isEqualTo(owed.mana().getManaValue());
                }
            }
        }

        @Test
        @CardUsed({BondOfAgony.class, BitterTriumph.class, TerrorOfThePeaks.class, Shock.class})
        @DisplayName("The life its own X, an additional cost nothing else pays and its target take besides")
        void lifeBesidesTheMana() {
            Card bond = inHand(new BondOfAgony());
            assertThat(owed(bond, CastRequest.builder().xValue(4)).life()).isEqualTo(4);
            assertThat(owed(bond, CastRequest.builder()).life()).isZero();

            Card shock = inHand(new Shock());
            UUID terror = harness.addToBattlefieldAndReturn(player2, new TerrorOfThePeaks()).getId();
            assertThat(owed(shock, CastRequest.builder().targetId(terror)).life()).isEqualTo(3);
            assertThat(owed(shock, CastRequest.builder().targetId(player2.getId())).life()).isZero();

            Card triumph = inHand(new BitterTriumph(), new Shock());
            assertThat(owed(triumph, CastRequest.builder()).life()).isZero();
            assertThat(owed(inHand(triumph), CastRequest.builder()).life()).isEqualTo(3);
        }

        @Test
        @CardUsed({SnuffOut.class, Swamp.class})
        @DisplayName("The life of the alternative cost named instead of the mana cost")
        void lifeOfAlternativeCost() {
            harness.addToBattlefield(player1, new Swamp());
            Card snuffOut = inHand(new SnuffOut());
            HandAlternativeCost payLife = gqs.castGrants().handAlternativeCosts(gd, player1.getId(), snuffOut, null).getFirst();

            assertThat(costs().leastPayment(gd, player1.getId(), snuffOut, Zone.HAND, CastRequest.builder().build(),
                    payLife).life()).isEqualTo(4);
            assertThat(owed(snuffOut, CastRequest.builder()).life()).isZero();
        }

        @Test
        @DisplayName("Black mana as life where K'rrik lets its controller pay it")
        void lifeForBlackMana() {
            Card hauler = inHand(new FenHauler());
            assertThat(owed(hauler, CastRequest.builder()).mana().getColoredCosts()).containsKey(ManaColor.BLACK);

            harness.addToBattlefield(player1, new KrrikSonOfYawgmoth());
            assertThat(owed(hauler, CastRequest.builder()).mana().canPay(mana(ManaColor.BLUE, 6))).isTrue();
        }
    }

    @Nested
    @DisplayName("The greatest X")
    class GreatestX {

        private int greatest(Card card, CastRequest.Builder request, ManaPool pool) {
            return costs().greatestX(gd, player1.getId(), card, Zone.HAND, request.build(), pool).orElseThrow();
        }

        @Test
        @DisplayName("Leaves the mana the planned target costs")
        void leavesTargetTax() {
            Card blaze = inHand(new Blaze());
            UUID regent = harness.addToBattlefieldAndReturn(player2, new IcefallRegent()).getId();

            assertThat(greatest(blaze, CastRequest.builder(), mana(ManaColor.RED, 5))).isEqualTo(4);
            assertThat(greatest(blaze, CastRequest.builder().targetId(regent), mana(ManaColor.RED, 5)))
                    .isEqualTo(2);
            assertThat(greatest(blaze, CastRequest.builder().targetId(regent), mana(ManaColor.RED, 2)))
                    .isEqualTo(-1);
        }

        @Test
        @DisplayName("Counts the hand cards that could be exiled to reduce the cost")
        void countsHandExiles() {
            Card march = inHand(new MarchOfSwirlingMist(), new Shock(), new Mulldrifter());

            assertThat(greatest(march, CastRequest.builder(), mana(ManaColor.BLUE, 1))).isEqualTo(2);
        }

        @Test
        @DisplayName("Is at most the cards in the graveyard of the player whose cards the spell targets")
        void capsAtTargetedGraveyard() {
            Card suffer = inHand(new SufferThePast());
            harness.setGraveyard(player1, List.of(new Island(), new Island(), new Island()));
            harness.setGraveyard(player2, List.of(new Island()));

            assertThat(greatest(suffer, CastRequest.builder().targetId(player2.getId()),
                    mana(ManaColor.BLACK, 7))).isEqualTo(1);
            assertThat(greatest(suffer, CastRequest.builder(), mana(ManaColor.BLACK, 7))).isEqualTo(3);
        }

        @Test
        @DisplayName("Is at most the cards of the fullest graveyard for a spell that targets X in a single one")
        void capsAtFullestSingleGraveyard() {
            Card feast = inHand(new RatsFeast());

            assertThat(greatest(feast, CastRequest.builder(), mana(ManaColor.BLACK, 5))).isZero();

            harness.setGraveyard(player1, List.of(new Island()));
            harness.setGraveyard(player2, List.of(new Island(), new Island()));

            assertThat(greatest(feast, CastRequest.builder(), mana(ManaColor.BLACK, 5))).isEqualTo(2);
        }

        @Test
        @DisplayName("Counts only the mana the spell lets X be paid with")
        void colorsOfX() {
            Card drainLife = inHand(new DrainLife());
            ManaPool pool = mana(ManaColor.BLACK, 3);
            pool.add(ManaColor.RED, 4);

            assertThat(greatest(drainLife, CastRequest.builder(), pool)).isEqualTo(2);
        }

        @Test
        @DisplayName("Without a pool is what the cards it takes allow, whatever the mana")
        void whateverThePrice() {
            Card suffer = inHand(new SufferThePast());
            harness.setGraveyard(player2, List.of(new Island(), new Island()));

            assertThat(greatest(suffer, CastRequest.builder(), null)).isEqualTo(2);
        }

        @Test
        @DisplayName("Is none for a spell without an X")
        void noneWithoutX() {
            Card shock = inHand(new Shock());

            assertThat(costs().greatestX(gd, player1.getId(), shock, Zone.HAND,
                    CastRequest.builder().build(), mana(ManaColor.RED, 5))).isEmpty();
        }
    }

    @Nested
    @DisplayName("Castable naming no cost")
    class NamingNoCost {

        private boolean castable(Card card, ManaPool pool) {
            return GameTestEngineContext.get().getBean(GameActionAvailabilityService.class).castLegality()
                    .castableNamingNoCost(gd, new CastCandidate(player1.getId(), card, Zone.HAND, player1.getId()),
                            pool, 0);
        }

        private boolean playable(Card card, ManaPool pool) {
            return GameTestEngineContext.get().getBean(GameActionAvailabilityService.class)
                    .isCardPlayable(gd, player1.getId(), card, pool, 0);
        }

        @Test
        @DisplayName("Not a creature only its evoke cost could be paid for")
        void notThroughEvoke() {
            Card mulldrifter = inHand(new Mulldrifter());

            assertThat(playable(mulldrifter, mana(ManaColor.BLUE, 3))).isTrue();
            assertThat(castable(mulldrifter, mana(ManaColor.BLUE, 3))).isFalse();
            assertThat(castable(mulldrifter, mana(ManaColor.BLUE, 5))).isTrue();
        }

        @Test
        @DisplayName("Not a spell that needs more target cards in its caster's graveyard than lie there")
        void needsItsGraveyardTargets() {
            Card duet = inHand(new DeathsDuet());
            harness.setGraveyard(player1, List.of(new GrizzlyBears(), new Island()));

            assertThat(playable(duet, mana(ManaColor.BLACK, 3))).isFalse();

            harness.setGraveyard(player1, List.of(new GrizzlyBears(), new Mulldrifter()));

            assertThat(playable(duet, mana(ManaColor.BLACK, 3))).isTrue();
        }

        @Test
        @DisplayName("Not a creature card only its Adventure could be cast of")
        void notThroughAdventure() {
            Card giant = inHand(new BonecrusherGiant());
            harness.addToBattlefield(player2, new GrizzlyBears());

            assertThat(playable(giant, mana(ManaColor.RED, 2))).isTrue();
            assertThat(castable(giant, mana(ManaColor.RED, 2))).isFalse();
            assertThat(castable(giant, mana(ManaColor.RED, 3))).isTrue();
        }

        @Test
        @DisplayName("A modal double-faced card its caster could only play as the land one of its modes chooses")
        void asTheLandAModeChooses() {
            assertThat(castable(inHand(new AgadeemsAwakening()), new ManaPool())).isTrue();
        }

        @Test
        @DisplayName("A spell the hand cards exiled to reduce its cost make payable")
        void throughHandExiles() {
            Card march = inHand(new MarchOfSwirlingMist(), new Mulldrifter());

            assertThat(castable(march, mana(ManaColor.BLUE, 1))).isTrue();
        }
    }
}
