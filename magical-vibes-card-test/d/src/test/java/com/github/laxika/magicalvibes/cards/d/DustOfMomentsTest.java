package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.f.FomoriNomad;
import com.github.laxika.magicalvibes.cards.l.LostAuramancers;
import com.github.laxika.magicalvibes.cards.r.RealityStrobe;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExiledCards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DustOfMoments.class, RealityStrobe.class, FomoriNomad.class, LostAuramancers.class})
class DustOfMomentsTest extends BaseCardTest {

    @Test
    @DisplayName("Removes two time counters from every permanent and suspended card")
    void removesTwoTimeCountersFromEveryPermanentAndSuspendedCard() {
        Permanent ownPermanent = permanentWithTimeCounters(player1, 3);
        Permanent opposingPermanent = permanentWithTimeCounters(player2, 1);
        Permanent withoutTimeCounters = harness.addToBattlefieldAndReturn(player2, new FomoriNomad());
        RealityStrobe ownSuspended = suspendedCard(player1, 4);
        RealityStrobe opposingSuspended = suspendedCard(player2, 3);

        cast(0);

        assertThat(ownPermanent.getCounterCount(CounterType.TIME)).isEqualTo(1);
        assertThat(opposingPermanent.getCounterCount(CounterType.TIME)).isZero();
        assertThat(withoutTimeCounters.getCounterCount(CounterType.TIME)).isZero();
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME))
                .containsEntry(ownSuspended.getId(), 2)
                .containsEntry(opposingSuspended.getId(), 1);
    }

    @Test
    @DisplayName("Puts two time counters on permanents with time counters and suspended cards")
    void putsTwoTimeCountersOnPermanentsWithTimeCountersAndSuspendedCards() {
        Permanent withTimeCounters = permanentWithTimeCounters(player1, 1);
        Permanent withoutTimeCounters = harness.addToBattlefieldAndReturn(player2, new FomoriNomad());
        RealityStrobe ownSuspended = suspendedCard(player1, 2);
        RealityStrobe opposingSuspended = suspendedCard(player2, 4);

        cast(1);

        assertThat(withTimeCounters.getCounterCount(CounterType.TIME)).isEqualTo(3);
        assertThat(withoutTimeCounters.getCounterCount(CounterType.TIME)).isZero();
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME))
                .containsEntry(ownSuspended.getId(), 4)
                .containsEntry(opposingSuspended.getId(), 6);
    }

    @Test
    @DisplayName("Removing last time counter from suspended card offers its suspend cast")
    void removingLastTimeCounterFromSuspendedCardOffersItsSuspendCast() {
        Permanent permanent = permanentWithTimeCounters(player1, 3);
        RealityStrobe suspended = suspendedCard(player2, 1);

        cast(0);

        assertThat(permanent.getCounterCount(CounterType.TIME)).isEqualTo(1);
        assertThat(ExiledCards.withCounter(gd, CounterType.TIME)).doesNotContainKey(suspended.getId());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    @Test
    @DisplayName("Ignores exiled cards with non suspend time counters")
    void ignoresExiledCardsWithNonSuspendTimeCounters() {
        RealityStrobe suspended = suspendedCard(player1, 3);
        FomoriNomad exiledCardWithNonSuspendCounters = new FomoriNomad();
        harness.setExile(player2, List.of(exiledCardWithNonSuspendCounters));
        gd.setExiledCardCounters(exiledCardWithNonSuspendCounters.getId(), CounterType.TIME, 4);
        gd.exiledCardsWithNonSuspendTimeCounters.add(exiledCardWithNonSuspendCounters.getId());

        cast(0);

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME))
                .containsEntry(suspended.getId(), 1)
                .containsEntry(exiledCardWithNonSuspendCounters.getId(), 4);
    }

    @Test
    @DisplayName("Removing last time counters triggers vanishing sacrifice")
    void removingLastTimeCountersTriggersVanishingSacrifice() {
        Permanent auramancers = harness.addToBattlefieldAndReturn(player2, new LostAuramancers());
        auramancers.setCounterCount(CounterType.TIME, 2);

        cast(0);
        resolveAllTriggers();

        assertThat(auramancers.getCounterCount(CounterType.TIME)).isZero();
        harness.assertNotOnBattlefield(player2, "Lost Auramancers");
        harness.assertInGraveyard(player2, "Lost Auramancers");
    }

    @Test
    @DisplayName("Adding counters affects opposing permanents and preserves other counter types")
    void addingCountersAffectsOpposingPermanentsAndPreservesOtherCounterTypes() {
        Permanent opposingPermanent = permanentWithTimeCounters(player2, 2);
        opposingPermanent.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent withoutTimeCounters = harness.addToBattlefieldAndReturn(player1, new FomoriNomad());
        withoutTimeCounters.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        cast(1);

        assertThat(opposingPermanent.getCounterCount(CounterType.TIME)).isEqualTo(4);
        assertThat(opposingPermanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(withoutTimeCounters.getCounterCount(CounterType.TIME)).isZero();
        assertThat(withoutTimeCounters.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Adding counters ignores non suspend counters and exiled suspend cards without time counters")
    void addingCountersIgnoresNonSuspendCountersAndExiledSuspendCardsWithoutTimeCounters() {
        RealityStrobe withoutTimeCounters = suspendedCard(player1, 0);
        FomoriNomad nonSuspended = new FomoriNomad();
        harness.setExile(player2, List.of(nonSuspended));
        gd.setExiledCardCounters(nonSuspended.getId(), CounterType.TIME, 3);
        gd.exiledCardsWithNonSuspendTimeCounters.add(nonSuspended.getId());

        cast(1);

        assertThat(ExiledCards.withCounter(gd, CounterType.TIME))
                .doesNotContainKey(withoutTimeCounters.getId())
                .containsEntry(nonSuspended.getId(), 3);
        assertThat(gd.findExiledCard(withoutTimeCounters.getId())).isNotNull();
    }

    private Permanent permanentWithTimeCounters(Player player, int count) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, new FomoriNomad());
        permanent.setCounterCount(CounterType.TIME, count);
        return permanent;
    }

    private RealityStrobe suspendedCard(Player owner, int timeCounters) {
        RealityStrobe card = new RealityStrobe();
        harness.setExile(owner, List.of(card));
        gd.setExiledCardCounters(card.getId(), CounterType.TIME, timeCounters);
        return card;
    }

    private void cast(int mode) {
        harness.setHand(player1, List.of(new DustOfMoments()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castModalInstant(player1, 0, mode, List.of());
        harness.passBothPriorities();
    }
}
