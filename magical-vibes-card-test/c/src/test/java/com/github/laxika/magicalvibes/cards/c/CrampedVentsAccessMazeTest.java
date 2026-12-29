package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.a.AncestralVision;
import com.github.laxika.magicalvibes.cards.a.AngelOfJubilation;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.PlatinumEmperion;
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

@CardUsed({AncestralVision.class, AngelOfJubilation.class, PlatinumEmperion.class, Forest.class,
        CrampedVentsAccessMaze.class, GrizzlyBears.class, GiantGrowth.class})
class CrampedVentsAccessMazeTest extends BaseCardTest {

    @Test
    @DisplayName("Unlocking Cramped Vents deals 6 damage to an opponent's creature and gains life equal to the excess")
    void crampedVentsDealsSixDamageAndGainsExcessDamageAsLife() {
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        Permanent room = castRoom(0);

        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(24);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(room);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
    }

    @Test
    @DisplayName("Cramped Vents can't target a creature its controller controls")
    void crampedVentsCannotTargetAControlledCreature() {
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        castRoom(0);

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, ownCreature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid permanent");
    }

    @Test
    @DisplayName("Access Maze lets its controller cast a spell from hand by paying life equal to its mana value")
    void accessMazeAllowsOneHandSpellPerTurnByPayingLife() {
        harness.setLife(player1, 20);
        castRoom(1);

        harness.setHand(player1, List.of(new GrizzlyBears()));
        castForMazeLife(() -> harness.castCreature(player1, 0));

        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Access Maze offers no life payment until its door is unlocked, then only once each turn")
    void accessMazeIsLockedUntilItsDoorIsUnlockedAndLimitedToOncePerTurn() {
        harness.setLife(player1, 20);
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        castRoom(0);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new GrizzlyBears()));
        assertThatThrownBy(() -> castForMazeLife(() -> harness.castCreature(player1, 0)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Card does not have that alternative cost");

        Permanent room = findPermanent(player1, "Cramped Vents // Access Maze");
        harness.addMana(player1, ManaColor.BLACK, 7);
        harness.unlockRoomDoor(player1, gd.playerBattlefields.get(player1.getId()).indexOf(room), 1);
        resolveAllTriggers();

        harness.setHand(player1, List.of(new GrizzlyBears()));
        castForMazeLife(() -> harness.castCreature(player1, 0));
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new GrizzlyBears()));
        assertThatThrownBy(() -> castForMazeLife(() -> harness.castCreature(player1, 0)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Card does not have that alternative cost");
    }

    @Test
    @DisplayName("Cramped Vents counts damage already marked on the creature when finding the excess")
    void crampedVentsCountsDamageAlreadyMarkedWhenDeterminingExcess() {
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        target.setMarkedDamage(1);
        castRoom(0);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(25);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
    }

    @Test
    @DisplayName("Unlocking Cramped Vents after casting Access Maze deals the damage")
    void unlockingCrampedVentsAfterCastingAccessMazeTriggersDamage() {
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        Permanent room = castRoom(1);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);

        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.unlockRoomDoor(player1, gd.playerBattlefields.get(player1.getId()).indexOf(room), 0);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(24);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
    }

    @Test
    @DisplayName("Access Maze can't pay more life than its controller has")
    void accessMazeCannotPayMoreLifeThanTheControllerHas() {
        castRoom(1);
        harness.setLife(player1, 1);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> castForMazeLife(() -> harness.castCreature(player1, 0)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Cannot pay the alternative cost");
        assertThat(gd.getLife(player1.getId())).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(2);
    }

    @Test
    @DisplayName("Access Maze can be used again on its controller's next turn")
    void accessMazeCanBeUsedAgainOnTheNextControllerTurn() {
        harness.setHand(player2, List.of());
        castRoom(1);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        castForMazeLife(() -> harness.castCreature(player1, 0));
        harness.passBothPriorities();
        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        harness.passUntilWithNoAttackers(player1, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        castForMazeLife(() -> harness.castCreature(player1, 0));

        assertThat(gd.getLife(player1.getId())).isEqualTo(16);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Cramped Vents gains no life when all its damage is needed to be lethal")
    void crampedVentsGainsNoLifeWhenAllDamageIsNeededToBeLethal() {
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 4);
        castRoom(0);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
    }

    @Test
    @DisplayName("Access Maze offers no life payment during an opponent's turn")
    void accessMazeDoesNotAllowLifePaymentDuringAnOpponentsTurn() {
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        castRoom(1);
        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new GiantGrowth()));

        assertThatThrownBy(() -> castForMazeLife(() -> harness.castInstant(player1, 0, target.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Card does not have that alternative cost");
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.stack).isEmpty();

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castInstant(player1, 0, target.getId());
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.stack).hasSize(1);
    }

    private Permanent castRoom(int doorIndex) {
        harness.setHand(player1, List.of(new CrampedVentsAccessMaze()));
        harness.addMana(player1, ManaColor.BLACK, doorIndex == 0 ? 4 : 7);
        harness.castModalSorcery(player1, 0, doorIndex, List.of());
        harness.passBothPriorities();
        return findPermanent(player1, "Cramped Vents // Access Maze");
    }

    private void castForMazeLife(Runnable cast) {
        harness.castNaming(harness.permanentAlternativeCostId(player1, "Cramped Vents // Access Maze"), cast);
    }

    @Test
    @DisplayName("A spell with mana value 0 is offered and cast for 0 life while players can't pay life")
    void zeroLifeIsPaidWhilePlayersCantPayLife() {
        castRoom(1);
        harness.addToBattlefield(player1, new AngelOfJubilation());
        harness.setHand(player1, List.of(new AncestralVision()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));

        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId())).contains(0);
        castForMazeLife(() -> harness.castSorcery(player1, 0, player1.getId()));
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("A spell with mana value 0 is offered and cast for 0 life while its caster can't lose life")
    void zeroLifeIsPaidWhileItsCasterCantLoseLife() {
        castRoom(1);
        harness.addToBattlefield(player1, new PlatinumEmperion());
        harness.setHand(player1, List.of(new AncestralVision()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));

        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId())).contains(0);
        castForMazeLife(() -> harness.castSorcery(player1, 0, player1.getId()));
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }
}
