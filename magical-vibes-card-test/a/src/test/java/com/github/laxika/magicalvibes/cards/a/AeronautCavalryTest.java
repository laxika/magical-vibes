package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.b.Bitterblossom;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.y.YotianSoldier;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AeronautCavalry.class, GrizzlyBears.class, YotianSoldier.class,
        ArtificialEvolution.class, Bitterblossom.class, Unsummon.class})
class AeronautCavalryTest extends BaseCardTest {

    @Test
    @DisplayName("ETB puts a +1/+1 counter on another Soldier you control")
    void etbPutsCounterOnAnotherSoldierYouControl() {
        harness.addToBattlefield(player1, new YotianSoldier());
        harness.setHand(player1, List.of(new AeronautCavalry()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        UUID soldierId = harness.getPermanentId(player1, "Yotian Soldier");
        harness.castCreature(player1, 0, soldierId);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent soldier = findPermanent(player1, "Yotian Soldier");
        assertThat(soldier.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("ETB does not target a non-Soldier creature you control")
    void etbDoesNotTargetNonSoldier() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AeronautCavalry()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Aeronaut Cavalry");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The counter is still put on the target after Aeronaut Cavalry leaves the battlefield")
    void resolvesAfterSourceLeavesBattlefield() {
        Permanent soldier = harness.addToBattlefieldAndReturn(player1, new YotianSoldier());
        harness.setHand(player1, List.of(new AeronautCavalry(), new Unsummon()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.castCreature(player1, 0, soldier.getId());
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, harness.getPermanentId(player1, "Aeronaut Cavalry"));
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Aeronaut Cavalry");
        harness.passBothPriorities();

        assertThat(soldier.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("No other Soldier gets the counter when the target leaves before the ability resolves")
    void doesNothingWhenTargetLeavesBattlefield() {
        Permanent soldier = harness.addToBattlefieldAndReturn(player1, new YotianSoldier());
        Permanent otherSoldier = harness.addToBattlefieldAndReturn(player1, new YotianSoldier());
        harness.setHand(player1, List.of(new AeronautCavalry(), new Unsummon()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.castCreature(player1, 0, soldier.getId());
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, soldier.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(otherSoldier.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(findPermanent(player1, "Aeronaut Cavalry")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("ETB cannot target Aeronaut Cavalry itself when you control no other Soldier")
    void cannotTargetItselfWhenNoOtherSoldierExists() {
        harness.setHand(player1, List.of(new AeronautCavalry()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Aeronaut Cavalry")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("ETB cannot target a Soldier an opponent controls")
    void cannotTargetOpponentsSoldier() {
        harness.addToBattlefield(player2, new AeronautCavalry());
        harness.setHand(player1, List.of(new AeronautCavalry()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanent(player2, "Aeronaut Cavalry")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("ETB can target another Aeronaut Cavalry you control")
    void canTargetAnotherCopyOfAeronautCavalry() {
        Permanent other = harness.addToBattlefieldAndReturn(player1, new AeronautCavalry());
        harness.setHand(player1, List.of(new AeronautCavalry()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castCreature(player1, 0, other.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(other.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(findPermanents(player1, "Aeronaut Cavalry"))
                .filteredOn(permanent -> !permanent.getId().equals(other.getId()))
                .singleElement()
                .satisfies(permanent -> assertThat(permanent
                        .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero());
    }

    @Test
    @DisplayName("ETB can put the counter on a noncreature Soldier permanent you control")
    void canPutCounterOnNoncreatureKindredSoldier() {
        Permanent soldier = harness.addToBattlefieldAndReturn(player1, new Bitterblossom());
        harness.setHand(player1, List.of(new ArtificialEvolution(), new AeronautCavalry()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, soldier.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "FAERIE");
        harness.handleListChoice(player1, "SOLDIER");

        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.castCreature(player1, 0, soldier.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(soldier.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }
}
