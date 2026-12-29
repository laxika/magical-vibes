package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.c.ClingToDust;
import com.github.laxika.magicalvibes.cards.f.FlashOfInsight;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GlimpseTheUnthinkablePlaytest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HorobisWhisper;
import com.github.laxika.magicalvibes.cards.k.KessDissidentMage;
import com.github.laxika.magicalvibes.cards.m.MaestrosAscendancy;
import com.github.laxika.magicalvibes.cards.q.QuilledGreatwurm;
import com.github.laxika.magicalvibes.cards.s.SpinningDarkness;
import com.github.laxika.magicalvibes.cards.s.SummonsOfSaruman;
import com.github.laxika.magicalvibes.cards.v.VitalSurge;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.CastSpellsFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.service.spell.CastCosts;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The hand cards, graveyard cards and counters an alternative cost, a cost to cast from a graveyard and a splice cost take. */
@CardUsed({ClingToDust.class, FlashOfInsight.class, Forest.class, GlimpseTheUnthinkablePlaytest.class,
        GrizzlyBears.class, HorobisWhisper.class, KessDissidentMage.class, MaestrosAscendancy.class,
        QuilledGreatwurm.class, SpinningDarkness.class, SummonsOfSaruman.class, VitalSurge.class})
@DisplayName("Cards and counters that pay a cost of a cast")
class CardAndCounterCostsOfCastsTest extends BaseCardTest {

    private void castableTurn() {
        harness.setHand(player1, List.of());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private List<Integer> offeredFromGraveyard() {
        return harness.getGameActionAvailabilityService().getPlayableFlashbackIndices(gd, player1.getId());
    }

    @Test
    @DisplayName("A flashback cost that exiles X graveyard cards is offered, as X can be 0")
    void flashbackExilingXCardsIsOffered() {
        castableTurn();
        harness.setGraveyard(player1, List.of(new FlashOfInsight()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThat(offeredFromGraveyard()).containsExactly(0);
    }

    @Test
    @DisplayName("Summons of Saruman's flashback is offered with cards in the graveyard to exile")
    void summonsOfSarumanIsOffered() {
        castableTurn();
        harness.setGraveyard(player1, List.of(new SummonsOfSaruman(), new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.addMana(player1, ManaColor.RED, 5);

        assertThat(offeredFromGraveyard()).containsExactly(0);
    }

    @Test
    @DisplayName("A card's own escape cost doesn't have to be payable to cast it through another permission")
    void otherPermissionDoesNotAskForTheOwnCost() {
        castableTurn();
        harness.addToBattlefield(player1, new MaestrosAscendancy());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new ClingToDust(), new Forest()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThat(offeredFromGraveyard()).containsExactly(0);
    }

    @Test
    @DisplayName("A permission that asks for two discarded lands is offered only with two lands in hand")
    void permissionsDiscardCountsMatchingCards() {
        castableTurn();
        Card permission = new Forest();
        permission.addStaticEffect(new CastSpellsFromGraveyardEffect(new CardTypePredicate(CardType.CREATURE),
                List.of(new DiscardCardTypeCost(new CardTypePredicate(CardType.LAND), "land", 2)), true));
        harness.addToBattlefield(player1, permission);
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.setHand(player1, List.of(new Forest(), new GrizzlyBears()));
        assertThat(offeredFromGraveyard()).isEmpty();

        harness.setHand(player1, List.of(new Forest(), new Forest()));
        assertThat(offeredFromGraveyard()).containsExactly(0);
    }

    @Test
    @DisplayName("The caster chooses the graveyard cards a splice cost exiles")
    void casterChoosesTheCardsASpliceCostExiles() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card first = new Forest();
        Card third = new Forest();
        List<Card> graveyard = List.of(first, new Forest(), third, new Forest(), new Forest(), new Forest());
        castableTurn();
        harness.setHand(player1, List.of(new VitalSurge(), new HorobisWhisper()));
        harness.setGraveyard(player1, graveyard);
        harness.addMana(player1, ManaColor.GREEN, 2);

        gs.playCard(gd, player1, CastRequest.forCard(0).namedWay(true).targetId(target.getId())
                .pay(CostPayment.handCards(CastCosts.SPLICE_REVEAL, List.of(1)))
                .pay(CostPayment.graveyardCards(CostKey.of(CostKey.Group.SPLICE, 1), List.of(1, 3, 4, 5))).build());

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(first, third);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Counters can't be removed from a creature that can't be chosen to cast a card from the graveyard")
    void unchoosableCreatureLosesNoCounters() {
        castableTurn();
        Permanent glimpse = harness.addToBattlefieldAndReturn(player1, new GlimpseTheUnthinkablePlaytest());
        glimpse.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 6);
        harness.setGraveyard(player1, List.of(new QuilledGreatwurm()));
        harness.addMana(player1, ManaColor.GREEN, 6);

        assertThat(offeredFromGraveyard()).isEmpty();
        assertThatThrownBy(() -> harness.castFromGraveyardWithCounterCost(player1, 0,
                Collections.nCopies(6, glimpse.getId()))).isInstanceOf(IllegalStateException.class);
        assertThat(glimpse.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
    }

    @Test
    @DisplayName("The caster chooses which kinds of counters a cast from the graveyard removes")
    void casterChoosesTheKindsOfCountersRemoved() {
        castableTurn();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 6);
        bears.setCounterCount(CounterType.CHARGE, 1);
        harness.setGraveyard(player1, List.of(new QuilledGreatwurm()));
        harness.addMana(player1, ManaColor.GREEN, 6);

        harness.castFromGraveyardWithCounterCost(player1, 0, Collections.nCopies(6, bears.getId()));
        harness.handleListChoice(player1, CounterType.CHARGE.name());
        while (gd.interaction.isAwaitingInput()) {
            harness.handleListChoice(player1, CounterType.PLUS_ONE_PLUS_ONE.name());
        }

        assertThat(bears.getCounterCount(CounterType.CHARGE)).isZero();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A spell cast from the graveyard isn't one of the cards its own alternative cost exiles")
    void castSpellIsNotAmongTheCardsItsCostExiles() {
        castableTurn();
        harness.addToBattlefield(player1, new KessDissidentMage());
        harness.setGraveyard(player1, List.of(new ClingToDust(), new ClingToDust(), new SpinningDarkness()));

        assertThat(offeredFromGraveyard()).isEmpty();
    }
}
