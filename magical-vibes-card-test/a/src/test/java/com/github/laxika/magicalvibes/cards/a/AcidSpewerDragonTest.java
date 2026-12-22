package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ColossodonYearling;
import com.github.laxika.magicalvibes.cards.s.SoulSummons;
import com.github.laxika.magicalvibes.cards.u.UltimatePrice;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AcidSpewerDragon.class, ColossodonYearling.class, SoulSummons.class, UltimatePrice.class})
class AcidSpewerDragonTest extends BaseCardTest {

    @Test
    @DisplayName("Turning it face up for its megamorph cost puts a counter on it and on each other Dragon you control only")
    void megamorphCountersOtherDragonsYouControl() {
        Permanent otherDragon = harness.addToBattlefieldAndReturn(player1, new AcidSpewerDragon());
        Permanent opponentDragon = harness.addToBattlefieldAndReturn(player2, new AcidSpewerDragon());
        Permanent nonDragon = harness.addToBattlefieldAndReturn(player1, new ColossodonYearling());
        Permanent acidSpewerDragon = castFaceDown();

        turnFaceUpForMegamorphCost(acidSpewerDragon);
        harness.passBothPriorities();

        assertThat(acidSpewerDragon.isFaceDown()).isFalse();
        assertThat(acidSpewerDragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(otherDragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(nonDragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(opponentDragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The megamorph counter is put on it immediately, before the triggered ability resolves")
    void megamorphCounterIsPlacedBeforeDragonTriggerResolves() {
        Permanent otherDragon = harness.addToBattlefieldAndReturn(player1, new AcidSpewerDragon());
        Permanent dragon = castFaceDown();

        turnFaceUpForMegamorphCost(dragon);

        assertThat(dragon.isFaceDown()).isFalse();
        assertThat(dragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(otherDragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        harness.passBothPriorities();

        assertThat(dragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(otherDragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Turned face up by an effect, it gets no megamorph counter but other Dragons still get one")
    void turningFaceUpWithoutPayingMegamorphOnlyCountersOtherDragons() {
        Permanent otherDragon = harness.addToBattlefieldAndReturn(player1, new AcidSpewerDragon());
        Permanent dragon = castFaceDown();

        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, dragon);
        harness.passBothPriorities();

        assertThat(dragon.isFaceDown()).isFalse();
        assertThat(dragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(otherDragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A Dragon that enters before the triggered ability resolves also gets a counter")
    void dragonTriggerIncludesDragonsThatEnterBeforeResolution() {
        Permanent dragon = castFaceDown();

        turnFaceUpForMegamorphCost(dragon);
        Permanent newDragon = harness.enterBattlefieldAndReturn(player1, new AcidSpewerDragon());
        harness.passBothPriorities();

        assertThat(newDragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Manifested and turned face up for its mana cost, it gets no megamorph counter but other Dragons get one")
    void manifestedAndTurnedFaceUpForManaCostGetsNoMegamorphCounter() {
        Permanent otherDragon = harness.addToBattlefieldAndReturn(player1, new AcidSpewerDragon());
        Permanent dragon = manifest();

        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(dragon));
        harness.passBothPriorities();

        assertThat(dragon.isFaceDown()).isFalse();
        assertThat(dragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(otherDragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Manifested and turned face up for its megamorph cost, it gets the megamorph counter")
    void manifestedAndTurnedFaceUpForMegamorphCostGetsCounter() {
        Permanent otherDragon = harness.addToBattlefieldAndReturn(player1, new AcidSpewerDragon());
        Permanent dragon = manifest();

        turnFaceUpForMegamorphCost(dragon);
        harness.handleListChoice(player1, "Morph cost");
        harness.passBothPriorities();

        assertThat(dragon.isFaceDown()).isFalse();
        assertThat(dragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(otherDragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Other Dragons still get counters when it is destroyed in response to its triggered ability")
    void triggerResolvesAfterSourceIsDestroyed() {
        Permanent otherDragon = harness.addToBattlefieldAndReturn(player1, new AcidSpewerDragon());
        Permanent dragon = castFaceDown();
        turnFaceUpForMegamorphCost(dragon);

        harness.setHand(player2, List.of(new UltimatePrice()));
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.castAndResolveInstant(player2, 0, dragon.getId());

        harness.assertInGraveyard(player1, "Acid-Spewer Dragon");
        assertThat(otherDragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        harness.passBothPriorities();

        assertThat(otherDragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A face-down Dragon card you control has no subtypes and gets no counter")
    void faceDownDragonGetsNoCounter() {
        Permanent faceDownDragon = harness.addToBattlefieldAndReturn(player1, new AcidSpewerDragon());
        Permanent dragon = castFaceDown();
        faceDownDragon.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        turnFaceUpForMegamorphCost(dragon);
        harness.passBothPriorities();

        assertThat(dragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(faceDownDragon.isFaceDown()).isTrue();
        assertThat(faceDownDragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void turnFaceUpForMegamorphCost(Permanent dragon) {
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(dragon));
    }

    private Permanent manifest() {
        harness.setHand(player1, List.of(new SoulSummons()));
        harness.setLibrary(player1, List.of(new AcidSpewerDragon()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveSorcery(player1, 0, 0);
        return findFaceDownPermanent();
    }

    private Permanent castFaceDown() {
        harness.setHand(player1, List.of(new AcidSpewerDragon()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        return findFaceDownPermanent();
    }

    private Permanent findFaceDownPermanent() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isFaceDown)
                .findFirst()
                .orElseThrow();
    }
}
