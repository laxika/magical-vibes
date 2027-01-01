package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AinokWayfarer.class, Forest.class, Plains.class, RestInPeace.class, Shock.class})
class AinokWayfarerTest extends BaseCardTest {

    @Test
    @DisplayName("ETB mills three and offers a milled land for the hand")
    void acceptsMilledLand() {
        Plains plains = new Plains();
        harness.setLibrary(player1, plains, new Forest(), new AinokWayfarer());

        Permanent wayfarer = castAndResolveEtb();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        chooseOfferedCards(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).contains(plains);
        assertThat(wayfarer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Declining a milled land puts a +1/+1 counter on Ainok Wayfarer")
    void declinesMilledLandAndGetsCounter() {
        Plains plains = new Plains();
        harness.setLibrary(player1, plains, new Forest(), new AinokWayfarer());

        Permanent wayfarer = castAndResolveEtb();
        chooseOfferedCards(player1);

        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(plains);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
        assertThat(wayfarer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("No milled land automatically puts a +1/+1 counter on Ainok Wayfarer")
    void noMilledLandGetsCounter() {
        harness.setLibrary(player1, new AinokWayfarer(), new AinokWayfarer(), new AinokWayfarer());

        Permanent wayfarer = castAndResolveEtb();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(wayfarer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("A later milled land can be chosen without getting a counter")
    void choosesSecondMilledLand() {
        Plains plains = new Plains();
        Forest forest = new Forest();
        AinokWayfarer nonland = new AinokWayfarer();
        harness.setLibrary(player1, plains, forest, nonland);

        Permanent wayfarer = castAndResolveEtb();
        chooseOfferedCards(player1, 1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forest);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyInAnyOrder(plains, nonland);
        assertThat(wayfarer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Lands already in the graveyard are not eligible")
    void cannotReturnPreviouslyMilledLand() {
        Plains oldLand = new Plains();
        harness.setGraveyard(player1, List.of(oldLand));
        harness.setLibrary(player1, new AinokWayfarer(), new AinokWayfarer(), new AinokWayfarer());

        Permanent wayfarer = castAndResolveEtb();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(4).contains(oldLand);
        assertThat(wayfarer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A land can be returned when fewer than three cards remain")
    void returnsLandFromShortLibrary() {
        Forest forest = new Forest();
        harness.setLibrary(player1, forest);

        Permanent wayfarer = castAndResolveEtb();
        chooseOfferedCards(player1, 0);

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forest);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(wayfarer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("An empty library still results in a counter")
    void emptyLibraryGetsCounter() {
        harness.setLibrary(player1, List.of());

        Permanent wayfarer = castAndResolveEtb();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(wayfarer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A land milled into exile can still be put into hand")
    void returnsLandMilledIntoExile() {
        Forest forest = new Forest();
        harness.addToBattlefield(player2, new RestInPeace());
        harness.setLibrary(player1, new AinokWayfarer(), forest, new AinokWayfarer());

        Permanent wayfarer = castAndResolveEtb();
        assertThat(gd.findExiledCard(forest.getId())).isNotNull();
        chooseOfferedCards(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forest);
        assertThat(gd.findExiledCard(forest.getId())).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(wayfarer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A milled land can be put into hand after Ainok Wayfarer dies in response")
    void returnsLandAfterSourceDies() {
        Forest forest = new Forest();
        harness.setLibrary(player1, forest, new Plains(), new AinokWayfarer());
        castAndKillInResponse();

        harness.passBothPriorities();
        chooseOfferedCards(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forest);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Declining the land after Ainok Wayfarer dies in response puts no counter anywhere")
    void declinesLandAfterSourceDies() {
        Forest forest = new Forest();
        Permanent other = addCreatureReady(player1, new AinokWayfarer());
        harness.setLibrary(player1, forest, new Plains(), new AinokWayfarer());
        castAndKillInResponse();

        harness.passBothPriorities();
        chooseOfferedCards(player1);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(forest);
        assertThat(other.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    private void castAndKillInResponse() {
        AinokWayfarer card = new AinokWayfarer();
        harness.castFromHand(player1, card, "{1}{G}");
        harness.passBothPriorities();
        Permanent wayfarer = gd.playerBattlefields.get(player1.getId()).getLast();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, wayfarer.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(wayfarer);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.stack).hasSize(1);
    }

    private Permanent castAndResolveEtb() {
        harness.castFromHand(player1, new AinokWayfarer(), "{1}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        return findPermanent(player1, "Ainok Wayfarer");
    }
}
