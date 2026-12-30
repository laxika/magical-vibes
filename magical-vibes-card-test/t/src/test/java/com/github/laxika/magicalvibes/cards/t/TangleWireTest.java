package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.h.HyldaOfTheIcyCrown;
import com.github.laxika.magicalvibes.cards.k.KorHaven;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.m.Mossdog;
import com.github.laxika.magicalvibes.cards.n.NobleStand;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TangleWire.class, HyldaOfTheIcyCrown.class, KorHaven.class, Mossdog.class, NobleStand.class})
class TangleWireTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with four fade counters")
    void entersWithFourFadeCounters() {
        Permanent wire = harness.enterBattlefieldAndReturn(player1, new TangleWire());

        assertThat(wire.getCounterCount(CounterType.FADE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Taps the controller's matching permanents and removes a fade counter")
    void tapsMatchingPermanentsDuringOwnUpkeep() {
        Permanent wire = harness.enterBattlefieldAndReturn(player1, new TangleWire());
        Permanent mossdog = harness.enterBattlefieldAndReturn(player1, new Mossdog());
        Permanent haven = harness.enterBattlefieldAndReturn(player1, new KorHaven());
        Permanent stand = harness.enterBattlefieldAndReturn(player1, new NobleStand());

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(wire.getCounterCount(CounterType.FADE)).isEqualTo(3);
        assertThat(wire.isTapped()).isTrue();
        assertThat(mossdog.isTapped()).isTrue();
        assertThat(haven.isTapped()).isTrue();
        assertThat(stand.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Taps matching permanents controlled by the active opponent")
    void tapsOnlyActiveOpponentsPermanents() {
        Permanent wire = harness.enterBattlefieldAndReturn(player1, new TangleWire());
        Permanent ownHaven = harness.enterBattlefieldAndReturn(player1, new KorHaven());
        Permanent opponentMossdog = harness.enterBattlefieldAndReturn(player2, new Mossdog());
        Permanent opponentHaven = harness.enterBattlefieldAndReturn(player2, new KorHaven());
        Permanent opponentStand = harness.enterBattlefieldAndReturn(player2, new NobleStand());

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(wire.getCounterCount(CounterType.FADE)).isEqualTo(4);
        assertThat(ownHaven.isTapped()).isFalse();
        assertThat(opponentMossdog.isTapped()).isTrue();
        assertThat(opponentHaven.isTapped()).isTrue();
        assertThat(opponentStand.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Requires the affected player to choose exactly the required number")
    void choosesExactlyRequiredNumberWhenMoreAreAvailable() {
        Permanent wire = harness.enterBattlefieldAndReturn(player1, new TangleWire());
        wire.setCounterCount(CounterType.FADE, 1);
        Permanent firstMossdog = harness.enterBattlefieldAndReturn(player2, new Mossdog());
        Permanent secondMossdog = harness.enterBattlefieldAndReturn(player2, new Mossdog());

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.validIds()).containsExactlyInAnyOrder(firstMossdog.getId(), secondMossdog.getId());

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player2, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();

        harness.handlePermanentChosen(player2, firstMossdog.getId());

        assertThat(firstMossdog.isTapped()).isTrue();
        assertThat(secondMossdog.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Sacrifices itself when its last fade counter is gone")
    void sacrificesWhenNoFadeCountersRemain() {
        Permanent wire = harness.enterBattlefieldAndReturn(player1, new TangleWire());
        wire.setCounterCount(CounterType.FADE, 0);

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(wire);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(wire.getCard());
    }

    @Test
    void removingLastFadeCounterDoesNotSacrificeWire() {
        Permanent wire = harness.enterBattlefieldAndReturn(player1, new TangleWire());
        wire.setCounterCount(CounterType.FADE, 1);

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(wire.getCounterCount(CounterType.FADE)).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(wire);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(wire.getCard());
    }

    @Test
    void zeroFadeCountersDoNotTapOpponentsPermanents() {
        Permanent wire = harness.enterBattlefieldAndReturn(player1, new TangleWire());
        wire.setCounterCount(CounterType.FADE, 0);
        Permanent mossdog = harness.enterBattlefieldAndReturn(player2, new Mossdog());

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(mossdog.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(wire);
    }

    @Test
    void readsFadeCountersWhenTapTriggerResolves() {
        Permanent wire = harness.enterBattlefieldAndReturn(player1, new TangleWire());
        Permanent firstDog = harness.enterBattlefieldAndReturn(player2, new Mossdog());
        Permanent secondDog = harness.enterBattlefieldAndReturn(player2, new Mossdog());

        advanceToUpkeep(player2);
        wire.setCounterCount(CounterType.FADE, 1);
        resolveAllTriggers();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        harness.handlePermanentChosen(player2, secondDog.getId());

        assertThat(firstDog.isTapped()).isFalse();
        assertThat(secondDog.isTapped()).isTrue();
        assertThat(secondDog.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    void alreadyTappedPermanentsDoNotSatisfyTapRequirement() {
        Permanent wire = harness.enterBattlefieldAndReturn(player1, new TangleWire());
        wire.setCounterCount(CounterType.FADE, 1);
        Permanent tappedDog = harness.enterBattlefieldAndReturn(player2, new Mossdog());
        Permanent untappedDog = harness.enterBattlefieldAndReturn(player2, new Mossdog());

        advanceToUpkeep(player2);
        tappedDog.tap();
        resolveAllTriggers();

        assertThat(tappedDog.isTapped()).isTrue();
        assertThat(untappedDog.isTapped()).isTrue();
    }

    @Test
    void faceDownWireDoesNotTriggerDuringOpponentsUpkeep() {
        Permanent wire = harness.enterBattlefieldAndReturn(player1, new TangleWire());
        wire.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        Permanent mossdog = harness.enterBattlefieldAndReturn(player2, new Mossdog());

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(mossdog.isTapped()).isFalse();
        assertThat(wire.getCounterCount(CounterType.FADE)).isEqualTo(4);
    }

    @Test
    void wireWithoutAbilitiesDoesNotTriggerDuringOpponentsUpkeep() {
        Permanent wire = harness.enterBattlefieldAndReturn(player1, new TangleWire());
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, wire);
        Permanent mossdog = harness.enterBattlefieldAndReturn(player2, new Mossdog());

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(mossdog.isTapped()).isFalse();
        assertThat(wire.getCounterCount(CounterType.FADE)).isEqualTo(4);
    }

    @Test
    void faceDownWireDoesNotTriggerDuringOwnUpkeep() {
        Permanent wire = harness.enterBattlefieldAndReturn(player1, new TangleWire());
        wire.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        Permanent mossdog = harness.enterBattlefieldAndReturn(player1, new Mossdog());

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(wire.isTapped()).isFalse();
        assertThat(mossdog.isTapped()).isFalse();
        assertThat(wire.getCounterCount(CounterType.FADE)).isEqualTo(4);
    }

    @Test
    void tappedWireStillTriggersDuringOpponentsUpkeep() {
        Permanent wire = harness.enterBattlefieldAndReturn(player1, new TangleWire());
        wire.tap();
        Permanent mossdog = harness.enterBattlefieldAndReturn(player2, new Mossdog());

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(wire.isTapped()).isTrue();
        assertThat(mossdog.isTapped()).isTrue();
        assertThat(mossdog.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(wire.getCounterCount(CounterType.FADE)).isEqualTo(4);
    }

    @Test
    @DisplayName("A permanent that can't become tapped is no choice, so the other one is tapped")
    void permanentThatCantBecomeTappedIsNoChoice() {
        Permanent wire = harness.enterBattlefieldAndReturn(player1, new TangleWire());
        wire.setCounterCount(CounterType.FADE, 1);
        Permanent restricted = harness.enterBattlefieldAndReturn(player2, new Mossdog());
        restricted.addTapRestriction(java.util.UUID.randomUUID());
        Permanent free = harness.enterBattlefieldAndReturn(player2, new Mossdog());

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(restricted.isTapped()).isFalse();
        assertThat(free.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The opponent taps their own permanents, so it isn't you who tapped them")
    void theAffectedPlayerIsTheOneTapping() {
        harness.enterBattlefieldAndReturn(player1, new TangleWire());
        harness.addToBattlefield(player1, new HyldaOfTheIcyCrown());
        Permanent dog = harness.enterBattlefieldAndReturn(player2, new Mossdog());

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(dog.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
}
