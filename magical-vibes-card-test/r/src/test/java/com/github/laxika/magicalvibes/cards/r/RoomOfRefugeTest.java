package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.h.HobgoblinMantledMarauder;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({RoomOfRefuge.class, HobgoblinMantledMarauder.class})
class RoomOfRefugeTest extends BaseCardTest {

    @Test
    @DisplayName("Enters tapped and taps for one mana of the chosen color")
    void entersTappedAndAddsChosenColor() {
        harness.setHand(player1, List.of(new RoomOfRefuge()));
        harness.playLand(player1, 0);
        Permanent room = findPermanent(player1, "Room of Refuge");
        assertThat(room.isTapped()).isTrue();

        harness.handleListChoice(player1, "GREEN");
        assertThat(room.getChosenColor()).isEqualTo(CardColor.GREEN);

        harness.performUntapStep(player1);
        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Sacrifice ability puts two +1/+1 counters on target creature")
    void sacrificePutsTwoCounters() {
        Permanent room = harness.addToBattlefieldAndReturn(player1, new RoomOfRefuge());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new HobgoblinMantledMarauder());
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, 1, null, creature.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(room);
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        harness.assertInGraveyard(player1, "Room of Refuge");
    }

    @Test
    @DisplayName("Sacrifice ability cannot target a noncreature permanent")
    void cannotTargetNoncreature() {
        Permanent room = harness.addToBattlefieldAndReturn(player1, new RoomOfRefuge());
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, room.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(room);
    }

    @Test
    @DisplayName("Sacrifice ability can be activated only as a sorcery")
    void sorcerySpeedOnly() {
        harness.addToBattlefield(player1, new RoomOfRefuge());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new HobgoblinMantledMarauder());
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery speed");
    }
}
