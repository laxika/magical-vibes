package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.s.SoulSummons;
import com.github.laxika.magicalvibes.cards.t.TerritorialRoc;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AerieBowmasters.class, SoulSummons.class, TerritorialRoc.class})
class AerieBowmastersTest extends BaseCardTest {

    @Test
    @DisplayName("Turned face up for its megamorph cost, it gets a +1/+1 counter without using the stack")
    void megamorphPutsPlusOneCounterOnItWhenTurnedFaceUp() {
        harness.setHand(player1, List.of(new AerieBowmasters()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        Permanent bowmasters = findPermanent(player1, "Aerie Bowmasters");
        assertThat(bowmasters.isFaceDown()).isTrue();
        assertThat(bowmasters.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bowmasters));

        assertThat(bowmasters.isFaceDown()).isFalse();
        assertThat(bowmasters.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can't be turned face up for its normal mana cost when it was cast with megamorph")
    void cannotTurnFaceUpForItsManaCostWhenCastWithMegamorph() {
        harness.setHand(player1, List.of(new AerieBowmasters()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();

        Permanent bowmasters = findPermanent(player1, "Aerie Bowmasters");
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);
        int index = gd.playerBattlefields.get(player1.getId()).indexOf(bowmasters);

        assertThatThrownBy(() -> harness.turnFaceUp(player1, index))
                .isInstanceOf(IllegalStateException.class);

        assertThat(bowmasters.isFaceDown()).isTrue();
        assertThat(bowmasters.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @ParameterizedTest(name = "{0}: {1} counter(s)")
    @CsvSource({"Mana cost, 0", "Morph cost, 1"})
    @DisplayName("Manifested with mana for either cost, it gets a counter only if the megamorph cost is chosen")
    void manifestedBowmastersGetsCounterOnlyForTheChosenMegamorphCost(String chosenCost, int expectedCounters) {
        harness.setLibrary(player1, List.of(new AerieBowmasters()));
        harness.castFromHand(player1, new SoulSummons(), "{1}{W}");
        harness.passBothPriorities();

        Permanent bowmasters = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isManifested)
                .findFirst().orElseThrow();
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bowmasters));
        assertThat(bowmasters.isFaceDown()).isTrue();
        harness.handleListChoice(player1, chosenCost);

        assertThat(bowmasters.isFaceDown()).isFalse();
        assertThat(bowmasters.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(expectedCounters);
    }

    @Test
    @DisplayName("Cast face up, it gets no megamorph counter")
    void castingFaceUpDoesNotAddAMegamorphCounter() {
        harness.castFromHand(player1, new AerieBowmasters(), "{2}{G}{G}");
        harness.passBothPriorities();

        Permanent bowmasters = findPermanent(player1, "Aerie Bowmasters");
        assertThat(bowmasters.isFaceDown()).isFalse();
        assertThat(bowmasters.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Manifested and turned face up for its mana cost, it gets no megamorph counter")
    void manifestedBowmastersGetsNoCounterWhenTurnedFaceUpForItsManaCost() {
        harness.setLibrary(player1, List.of(new AerieBowmasters()));
        harness.castFromHand(player1, new SoulSummons(), "{1}{W}");
        harness.passBothPriorities();

        Permanent bowmasters = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isManifested)
                .findFirst().orElseThrow();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bowmasters));

        assertThat(bowmasters.isFaceDown()).isFalse();
        assertThat(bowmasters.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Manifested and turned face up for its megamorph cost, it gets a +1/+1 counter")
    void manifestedBowmastersCanTurnFaceUpByPayingItsMegamorphCost() {
        harness.setLibrary(player1, List.of(new AerieBowmasters()));
        harness.castFromHand(player1, new SoulSummons(), "{1}{W}");
        harness.passBothPriorities();

        Permanent bowmasters = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isManifested)
                .findFirst().orElseThrow();
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bowmasters));

        assertThat(bowmasters.isFaceDown()).isFalse();
        assertThat(bowmasters.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Turned face up without paying its megamorph cost, it gets no counter")
    void turningFaceUpWithoutPayingMegamorphCostDoesNotAddCounter() {
        harness.setHand(player1, List.of(new AerieBowmasters()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();

        Permanent bowmasters = findPermanent(player1, "Aerie Bowmasters");
        harness.inMutationScope(() -> gs.turnPermanentFaceUpWithoutPayingManaCost(gd, bowmasters));

        assertThat(bowmasters.isFaceDown()).isFalse();
        assertThat(bowmasters.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Can block a creature with flying only while face up")
    void reachAllowsBlockingFlyingOnlyWhileFaceUp() {
        Permanent attacker = harness.addToBattlefieldAndReturn(player2, new TerritorialRoc());
        harness.setHand(player1, List.of(new AerieBowmasters()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();

        Permanent bowmasters = findPermanent(player1, "Aerie Bowmasters");
        assertThat(harness.getBlockLegalityService().canBlockAttacker(gd, bowmasters, attacker,
                gd.playerBattlefields.get(player1.getId()))).isFalse();

        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bowmasters));

        assertThat(harness.getBlockLegalityService().canBlockAttacker(gd, bowmasters, attacker,
                gd.playerBattlefields.get(player1.getId()))).isTrue();
    }
}
