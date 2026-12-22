package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DragonsPrey;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArmamentDragon.class, GrizzlyBears.class, DragonsPrey.class})
class ArmamentDragonTest extends BaseCardTest {

    @Test
    @DisplayName("ETB can put all three +1/+1 counters on one creature you control")
    void distributesAllCountersToOneCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.declareDivision(Map.of(target.getId(), 3));

        castArmamentDragon();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("ETB distributes three +1/+1 counters among two creatures you control")
    void distributesCountersAmongTwoCreatures() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.declareDivision(Map.of(first.getId(), 1, second.getId(), 2));

        castArmamentDragon();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, first.getId());
        harness.handlePermanentChosen(player1, second.getId());
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("ETB cannot target an opponent's creature")
    void cannotTargetOpponentCreature() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.declareDivision(Map.of(ownCreature.getId(), 3));

        castArmamentDragon();
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(ownCreature.getId());
        assertThat(choice.validPermanentIds()).doesNotContain(opponentCreature.getId());

        harness.handlePermanentChosen(player1, ownCreature.getId());
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();

        assertThat(opponentCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Armament Dragon can put all three counters on itself")
    void canPutAllCountersOnItselfThroughDistributionChoice() {
        castArmamentDragon();
        harness.passBothPriorities();
        Permanent dragon = gd.playerBattlefields.get(player1.getId()).getFirst();

        harness.handlePermanentChosen(player1, dragon.getId());
        harness.handleListChoice(player1, "3");
        harness.passBothPriorities();

        assertThat(dragon.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("ETB puts one counter on each of three target creatures")
    void distributesOneCounterToEachOfThreeTargetsThroughDistributionChoice() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new ArmamentDragon());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new ArmamentDragon());
        Permanent third = harness.addToBattlefieldAndReturn(player1, new ArmamentDragon());

        castArmamentDragon();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, first.getId());
        harness.handlePermanentChosen(player1, second.getId());
        harness.handlePermanentChosen(player1, third.getId());
        harness.handleListChoice(player1, "1");
        harness.handleListChoice(player1, "1");
        harness.handleListChoice(player1, "1");
        harness.passBothPriorities();

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(third.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Counters assigned to a target that left the battlefield are not redistributed")
    void doesNotRedistributeCountersWhenOneTargetLeaves() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new ArmamentDragon());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new ArmamentDragon());

        castArmamentDragon();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, first.getId());
        harness.handlePermanentChosen(player1, second.getId());
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handleListChoice(player1, "1");
        harness.handleListChoice(player1, "2");

        gd.playerBattlefields.get(player1.getId()).remove(second);
        gd.playerGraveyards.get(player1.getId()).add(second.getCard());
        harness.passBothPriorities();

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The division must leave at least one counter for each chosen target")
    void eachTargetMustReceiveACounter() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castArmamentDragon();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, first.getId());
        harness.handlePermanentChosen(player1, second.getId());
        harness.handlePermanentChosen(player1, player1.getId());

        assertThatThrownBy(() -> harness.handleListChoice(player1, "3"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> harness.handleListChoice(player1, "0"))
                .isInstanceOf(IllegalArgumentException.class);

        harness.handleListChoice(player1, "2");
        harness.handleListChoice(player1, "1");
        harness.passBothPriorities();

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Counters assigned to a target destroyed in response are lost")
    void countersForDestroyedTargetAreLost() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castArmamentDragon();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, first.getId());
        harness.handlePermanentChosen(player1, second.getId());
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handleListChoice(player1, "2");
        harness.handleListChoice(player1, "1");

        destroyWithDragonsPrey(first.getId(), 2);
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.passBothPriorities();

        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The ability still distributes its counters after Armament Dragon is destroyed in response")
    void abilityResolvesWithoutItsSource() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castArmamentDragon();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handleListChoice(player1, "3");

        destroyWithDragonsPrey(harness.getPermanentId(player1, "Armament Dragon"), 4);
        harness.assertInGraveyard(player1, "Armament Dragon");
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    private void castArmamentDragon() {
        harness.castFromHand(player1, new ArmamentDragon(), "{3}{W}{B}{G}");
    }

    private void destroyWithDragonsPrey(UUID targetId, int genericMana) {
        harness.setHand(player2, List.of(new DragonsPrey()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, genericMana);
        harness.castAndResolveInstant(player2, 0, targetId);
    }
}
