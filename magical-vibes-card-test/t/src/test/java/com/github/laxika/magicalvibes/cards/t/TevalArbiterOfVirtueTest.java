package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.b.BogslithersEmbrace;
import com.github.laxika.magicalvibes.cards.b.BurstLightning;
import com.github.laxika.magicalvibes.cards.c.Capsize;
import com.github.laxika.magicalvibes.cards.c.CoralMerfolk;
import com.github.laxika.magicalvibes.cards.e.Everdream;
import com.github.laxika.magicalvibes.cards.e.Exsanguinate;
import com.github.laxika.magicalvibes.cards.k.KopalaWardenOfWaves;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SolitaryConfinement;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.spell.CastCostQuestions;
import com.github.laxika.magicalvibes.service.spell.CastCosts;
import com.github.laxika.magicalvibes.service.spell.CostCandidates;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TevalArbiterOfVirtue.class, Shock.class, ThinkTwice.class, Exsanguinate.class,
        SolitaryConfinement.class, BurstLightning.class, Capsize.class, Everdream.class, Trinisphere.class,
        KopalaWardenOfWaves.class, CoralMerfolk.class})
class TevalArbiterOfVirtueTest extends BaseCardTest {

    @Test
    @DisplayName("Controller's spell has delve and costs life equal to its mana value")
    void grantsDelveAndLosesSpellManaValueLife() {
        Card graveyardCard = new Shock();
        harness.addToBattlefield(player1, new TevalArbiterOfVirtue());
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.setHand(player1, List.of(new ThinkTwice()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        harness.castInstantWithMultipleGraveyardExile(player1, 0, null, List.of(0));

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(graveyardCard);

        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("Teval does not trigger for an opponent's spell")
    void doesNotTriggerForOpponentSpell() {
        harness.addToBattlefield(player1, new TevalArbiterOfVirtue());
        harness.forceActivePlayer(player2);
        harness.forceStep(com.github.laxika.magicalvibes.model.TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new ThinkTwice()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        int controllerLifeBefore = gd.playerLifeTotals.get(player1.getId());
        int casterLifeBefore = gd.playerLifeTotals.get(player2.getId());
        harness.castAndResolveInstant(player2, 0);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(controllerLifeBefore);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(casterLifeBefore);
    }

    @Test
    @DisplayName("Life loss includes the chosen X while the spell is on the stack")
    void lifeLossIncludesChosenX() {
        harness.addToBattlefield(player1, new TevalArbiterOfVirtue());
        harness.setHand(player1, List.of(new Exsanguinate()));
        harness.addMana(player1, ManaColor.BLACK, 5);
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());
        int opponentLifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.castSorcery(player1, 0, 3);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 5);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(opponentLifeBefore);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Delve can pay both generic mana in Think Twice's flashback cost")
    void delvePaysAlternativeFlashbackCost() {
        Card spell = new ThinkTwice();
        Card firstFuel = new ThinkTwice();
        Card secondFuel = new ThinkTwice();
        harness.addToBattlefield(player1, new TevalArbiterOfVirtue());
        harness.setGraveyard(player1, List.of(spell, firstFuel, secondFuel));
        harness.addMana(player1, ManaColor.BLUE, 1);
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        harness.castFromGraveyard(player1, 0, List.of(1, 2));

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(firstFuel, secondFuel);
        harness.passBothPriorities();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("Delve is optional and casting with mana still triggers life loss")
    void canPayManaWithoutDelving() {
        Card fuel = new ThinkTwice();
        harness.addToBattlefield(player1, new TevalArbiterOfVirtue());
        harness.setGraveyard(player1, List.of(fuel));
        harness.setHand(player1, List.of(new ThinkTwice()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 2);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(fuel);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Teval gains life from its combat damage")
    void combatDamageGainsLife() {
        harness.addToBattlefieldAndReturn(player1, new TevalArbiterOfVirtue()).setSummoningSick(false);
        harness.setLife(player1, 10);
        int opponentLifeBefore = gd.playerLifeTotals.get(player2.getId());

        declareAttackers(List.of(0));
        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(16);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(opponentLifeBefore - 6);
    }

    @Test
    @DisplayName("Shroud does not stop Teval's non-targeting life loss")
    void shroudDoesNotPreventLifeLoss() {
        harness.addToBattlefield(player1, new TevalArbiterOfVirtue());
        harness.addToBattlefield(player1, new SolitaryConfinement());
        harness.setHand(player1, List.of(new ThinkTwice()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 2);
    }

    /** Delve pays the generic mana of the whole total cost, additional costs and increases included (CR 702.66a, 601.2f). */
    @Nested
    @DisplayName("The delve it gives pays any generic mana of the total cost")
    class TotalCost {

        @Test
        @DisplayName("A kicker's generic mana")
        void kicker() {
            delveCast(new BurstLightning(), 5);
            harness.addMana(player1, ManaColor.RED, 1);

            assertDelves(CastRequest.forCard(0).targetId(player2.getId()).kicked(true).build(), 4);

            harness.passBothPriorities();
            resolveAllTriggers();
            harness.assertLife(player2, 16);
        }

        @Test
        @DisplayName("A buyback cost's generic mana")
        void buyback() {
            delveCast(new Capsize(), 5);
            harness.addMana(player1, ManaColor.BLUE, 2);

            assertDelves(CastRequest.forCard(0)
                    .targetId(harness.getPermanentId(player1, "Teval, Arbiter of Virtue")).buyback(true).build(), 4);
        }

        @Test
        @DisplayName("A splice cost's generic mana")
        void splice() {
            delveCast(new Shock(), 5);
            harness.setHand(player1, List.of(gd.playerHands.get(player1.getId()).getFirst(), new Everdream()));
            harness.addMana(player1, ManaColor.RED, 1);
            harness.addMana(player1, ManaColor.BLUE, 1);

            assertDelves(CastRequest.forCard(0).targetId(player2.getId())
                    .pay(CostPayment.handCards(CastCosts.SPLICE_REVEAL, List.of(1))).build(), 2);
        }

        @Test
        @DisplayName("What an opponent's permanent makes a spell that targets it cost more")
        void targetingTax() {
            harness.addToBattlefield(player2, new KopalaWardenOfWaves());
            harness.addToBattlefield(player2, new CoralMerfolk());
            delveCast(new Shock(), 5);
            harness.addMana(player1, ManaColor.RED, 1);

            assertDelves(CastRequest.forCard(0).targetId(harness.getPermanentId(player2, "Coral Merfolk")).build(), 2);
        }

        @Test
        @DisplayName("What a minimum total cost adds: the cards exiled pay a part of it rather than reducing it")
        void minimumTotalCost() {
            harness.addToBattlefield(player2, new Trinisphere());
            delveCast(new Shock(), 5);
            harness.addMana(player1, ManaColor.RED, 1);

            assertDelves(CastRequest.forCard(0).targetId(player2.getId()).build(), 2);
        }

        @Test
        @CardUsed(BogslithersEmbrace.class)
        @DisplayName("The mana of an additional cost paid with mana rather than otherwise")
        void manaSideOfAnEitherOrCost() {
            delveCast(new BogslithersEmbrace(), 6);
            harness.addMana(player1, ManaColor.BLACK, 1);

            assertDelves(CastRequest.forCard(0)
                    .targetId(harness.getPermanentId(player1, "Teval, Arbiter of Virtue"))
                    .announce(CostKey.alternative(CostKey.Group.ADDITIONAL, 0, 1)).build(),
                    CostKey.additional(1), 4);
        }

        /** Teval on the battlefield, {@code spell} in hand and {@code fuel} cards in the graveyard. */
        private void delveCast(Card spell, int fuel) {
            harness.addToBattlefield(player1, new TevalArbiterOfVirtue());
            harness.setGraveyard(player1, Stream.generate(ThinkTwice::new).limit(fuel).map(Card.class::cast).toList());
            harness.setHand(player1, List.of(spell));
        }

        /**
         * Asserts that the spell is offered as playable, that the cast is asked for exactly {@code generic} cards,
         * that one card more is refused with nothing paid, and that {@code generic} cards with the mana pay for it.
         */
        private void assertDelves(CastRequest request, int generic) {
            assertDelves(request, CostKey.additional(0), generic);
        }

        /** {@link #assertDelves(CastRequest, int)} for a spell whose delve is the cost {@code key}. */
        private void assertDelves(CastRequest request, CostKey key, int generic) {
            Card spell = gd.playerHands.get(player1.getId()).getFirst();
            assertThat(harness.publishedGameState(player1).playableCardIndices()).contains(0);

            CastCosts.PayableCost delve = GameTestEngineContext.get().getBean(CastCosts.class)
                    .additionalCosts(gd, player1.getId(), spell).stream().filter(part -> part.key().equals(key))
                    .findFirst().orElseThrow();
            CostCandidates question = GameTestEngineContext.get().getBean(CastCostQuestions.class).candidates(gd,
                    player1.getId(), new CastCostQuestions.Cast(Zone.HAND, spell, spell, request, true, null, null),
                    delve);
            assertThat(question.maximum()).isEqualTo(generic);
            assertThat(question.minimum()).isEqualTo(generic);

            int mana = gd.playerManaPools.get(player1.getId()).getTotal();
            assertThatThrownBy(() -> harness.getGameService().playCard(gd, player1, delving(request, key, generic + 1)))
                    .hasMessageContaining("Cannot exile more cards for delve");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(mana);
            assertThat(gd.stack).isEmpty();

            harness.getGameService().playCard(gd, player1, delving(request, key, generic));

            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(generic);
        }

        private CastRequest delving(CastRequest request, CostKey key, int cards) {
            return request.toBuilder().pay(CostPayment.graveyardCards(key, IntStream.range(0, cards).boxed().toList()))
                    .build();
        }
    }
}
