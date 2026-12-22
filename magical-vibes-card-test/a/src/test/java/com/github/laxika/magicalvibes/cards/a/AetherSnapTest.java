package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DarksteelCitadel;
import com.github.laxika.magicalvibes.cards.d.DrossGolem;
import com.github.laxika.magicalvibes.cards.i.IntangibleVibes;
import com.github.laxika.magicalvibes.cards.o.ObNixilisOfTheBlackOath;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AetherSnap.class, ArcboundWorker.class, DarksteelCitadel.class, DrossGolem.class,
        IntangibleVibes.class, ObNixilisOfTheBlackOath.class})
class AetherSnapTest extends BaseCardTest {

    @Test
    @DisplayName("Removes every counter from every permanent")
    void removesAllCountersFromAllPermanents() {
        Permanent ownPermanent = harness.addToBattlefieldAndReturn(player1, new DrossGolem());
        Permanent opponentPermanent = harness.addToBattlefieldAndReturn(player2, new DarksteelCitadel());
        ownPermanent.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        ownPermanent.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);
        ownPermanent.setCounterCount(CounterType.OIL, 4);
        opponentPermanent.setCounterCount(CounterType.CHARGE, 3);
        opponentPermanent.setCounterCount(CounterType.LORE, 1);
        castAetherSnap();

        assertThat(ownPermanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(ownPermanent.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
        assertThat(ownPermanent.getCounterCount(CounterType.OIL)).isZero();
        assertThat(opponentPermanent.getCounterCount(CounterType.CHARGE)).isZero();
        assertThat(opponentPermanent.getCounterCount(CounterType.LORE)).isZero();
    }

    @Test
    @DisplayName("Exiles tokens on both battlefields and leaves nontoken permanents")
    void exilesAllTokens() {
        Permanent ownPermanent = harness.addToBattlefieldAndReturn(player1, new DarksteelCitadel());
        Permanent opponentPermanent = harness.addToBattlefieldAndReturn(player2, new DrossGolem());
        harness.addToBattlefield(player1, token(new DrossGolem()));
        harness.addToBattlefield(player2, token(new DarksteelCitadel()));
        castAetherSnap();

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(ownPermanent);
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(opponentPermanent);
        assertThat(gd.getPlayerExiledCards(player1.getId())).noneMatch(Card::isToken);
        assertThat(gd.getPlayerExiledCards(player2.getId())).noneMatch(Card::isToken);
    }

    @Test
    @DisplayName("Exiles a token reduced to zero toughness before it can die")
    void exilesZeroToughnessTokenBeforeStateBasedActions() {
        Permanent worker = harness.addToBattlefieldAndReturn(player2, token(new ArcboundWorker()));
        worker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.addToBattlefield(player2, new DrossGolem());

        castAetherSnap();

        assertThat(worker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(worker);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A nontoken creature left with zero toughness is put into its owner's graveyard, not exiled")
    void nontokenCreatureWithoutCountersDies() {
        Permanent worker = harness.addToBattlefieldAndReturn(player2, new ArcboundWorker());
        worker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        castAetherSnap();

        harness.assertNotOnBattlefield(player2, "Arcbound Worker");
        harness.assertInGraveyard(player2, "Arcbound Worker");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A planeswalker that loses its loyalty counters is put into its owner's graveyard")
    void planeswalkerWithoutLoyaltyDies() {
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new ObNixilisOfTheBlackOath());
        planeswalker.setCounterCount(CounterType.LOYALTY, 3);

        castAetherSnap();

        harness.assertNotOnBattlefield(player2, "Ob Nixilis of the Black Oath");
        harness.assertInGraveyard(player2, "Ob Nixilis of the Black Oath");
    }

    @Test
    @DisplayName("Leaves counters on players alone")
    void doesNotRemovePlayerCounters() {
        gd.playerPoisonCounters.put(player1.getId(), 2);
        gd.playerPoisonCounters.put(player2.getId(), 3);

        castAetherSnap();

        assertThat(gd.playerPoisonCounters)
                .containsEntry(player1.getId(), 2)
                .containsEntry(player2.getId(), 3);
    }

    @Test
    @CardUsed({AetherSnap.class, DarksteelCitadel.class, DrossGolem.class, IntangibleVibes.class})
    @DisplayName("Exiles nontoken creatures that Intangible Vibes makes tokens")
    void exilesCreaturesMadeTokensByIntangibleVibes() {
        Permanent vibes = harness.addToBattlefieldAndReturn(player1, new IntangibleVibes());
        Permanent citadel = harness.addToBattlefieldAndReturn(player2, new DarksteelCitadel());
        harness.addToBattlefield(player1, new DrossGolem());
        harness.addToBattlefield(player2, new DrossGolem());

        castAetherSnap();

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(vibes);
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(citadel);
    }

    @Test
    @DisplayName("Resolves on an empty battlefield without targets")
    void resolvesOnEmptyBattlefield() {
        castAetherSnap();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Aether Snap");
    }

    private void castAetherSnap() {
        harness.castFromHand(player1, new AetherSnap(), "{3}{B}{B}");
        harness.passBothPriorities();
    }

    private Card token(Card card) {
        card.setToken(true);
        return card;
    }
}
