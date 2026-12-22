package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.r.RiseOfTheDarkRealms;
import com.github.laxika.magicalvibes.cards.s.Syncopate;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AscendantPackleader.class, AirElemental.class, GrizzlyBears.class, Syncopate.class,
        AbominationOfGudul.class, Humility.class, RiseOfTheDarkRealms.class})
class AscendantPackleaderTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with a +1/+1 counter if you control a permanent with mana value 4 or greater")
    void entersWithCounterWhenControllerHasPermanentWithManaValueFourOrGreater() {
        harness.addToBattlefield(player1, new AirElemental());

        Permanent packleader = castPackleader();

        assertThat(packleader.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Enters without a counter if you control no other permanent")
    void entersWithoutCounterWhenControllerHasNoQualifyingPermanent() {
        Permanent packleader = castPackleader();

        assertThat(packleader.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Gets a +1/+1 counter when you cast a spell with mana value 4 or greater")
    void getsCounterWhenControllerCastsSpellWithManaValueFourOrGreater() {
        Permanent packleader = harness.addToBattlefieldAndReturn(player1, new AscendantPackleader());
        harness.setHand(player1, List.of(new AirElemental()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(packleader.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Doesn't trigger when you cast a spell with mana value less than 4")
    void doesNotTriggerForSpellWithManaValueLessThanFour() {
        Permanent packleader = harness.addToBattlefieldAndReturn(player1, new AscendantPackleader());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(packleader.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Enters without a counter if only an opponent controls a permanent with mana value 4 or greater")
    void entersWithoutCounterForOpponentsQualifyingPermanent() {
        harness.addToBattlefield(player2, new AirElemental());

        Permanent packleader = castPackleader();

        assertThat(packleader.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Enters without a counter if your only other permanent has mana value less than 4")
    void entersWithoutCounterForControllersLowManaValuePermanent() {
        harness.addToBattlefield(player1, new GrizzlyBears());

        Permanent packleader = castPackleader();

        assertThat(packleader.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Enters with only one counter no matter how many qualifying permanents you control")
    void entersWithOnlyOneCounterForMultipleQualifyingPermanents() {
        harness.addToBattlefield(player1, new AirElemental());
        harness.addToBattlefield(player1, new AirElemental());

        Permanent packleader = castPackleader();

        assertThat(packleader.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Doesn't trigger when an opponent casts a spell with mana value 4 or greater")
    void doesNotTriggerForOpponentsQualifyingSpell() {
        Permanent packleader = harness.addToBattlefieldAndReturn(player2, new AscendantPackleader());
        harness.setHand(player1, List.of(new AirElemental()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(packleader.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The chosen X counts toward the mana value of the spell you cast")
    void countsChosenXInManaValueOfCastSpell() {
        Permanent packleader = harness.addToBattlefieldAndReturn(player1, new AscendantPackleader());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears, new Syncopate()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castCreature(player1, 0);

        harness.castInstant(player1, 0, 3, bears.getId());
        harness.passBothPriorities();

        assertThat(packleader.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The counter is put on it before the spell that triggered it resolves")
    void triggerResolvesBeforeTheSpell() {
        Permanent packleader = harness.addToBattlefieldAndReturn(player1, new AscendantPackleader());
        harness.castFromHand(player1, new AirElemental(), "{3}{U}{U}");

        harness.passBothPriorities();

        assertThat(packleader.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.assertNotOnBattlefield(player1, "Air Elemental");
    }

    @Test
    @DisplayName("Doesn't count a permanent with mana value 4 or greater that enters at the same time")
    void doesNotCountPermanentEnteringAtTheSameTime() {
        harness.setGraveyard(player1, List.of(new AirElemental(), new AscendantPackleader()));

        harness.castFromHand(player1, new RiseOfTheDarkRealms(), "{7}{B}{B}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Air Elemental");
        assertThat(findPermanent(player1, "Ascendant Packleader").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isZero();
    }

    @Test
    @DisplayName("Doesn't trigger for a face-down spell, which has mana value 0")
    void doesNotTriggerForFaceDownSpell() {
        Permanent packleader = harness.addToBattlefieldAndReturn(player1, new AscendantPackleader());

        castAbominationFaceDown();
        resolveAllTriggers();

        assertThat(packleader.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Enters without a counter if your only other permanent is face down and so has mana value 0")
    void entersWithoutCounterForFaceDownPermanent() {
        castAbominationFaceDown();
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement()
                .satisfies(permanent -> assertThat(permanent.isFaceDown()).isTrue());

        Permanent packleader = castPackleader();

        assertThat(packleader.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Enters without a counter when Humility, itself a permanent with mana value 4, removes its abilities")
    void entersWithoutCounterUnderHumility() {
        harness.addToBattlefield(player1, new Humility());

        Permanent packleader = castPackleader();

        assertThat(packleader.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void castAbominationFaceDown() {
        harness.setHand(player1, List.of(new AbominationOfGudul()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
    }

    private Permanent castPackleader() {
        harness.setHand(player1, List.of(new AscendantPackleader()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        return findPermanent(player1, "Ascendant Packleader");
    }
}
