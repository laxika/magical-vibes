package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.w.WallOfAir;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AliBaba.class, ArtificialEvolution.class, GrizzlyBears.class, WallOfAir.class})
class AliBabaTest extends BaseCardTest {

    @Test
    @DisplayName("{R}: Tap target Wall taps the targeted Wall")
    void tapsTargetWall() {
        harness.addToBattlefield(player1, new AliBaba());
        Permanent wall = harness.addToBattlefieldAndReturn(player2, new WallOfAir());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, wall.getId());
        harness.passBothPriorities();

        assertThat(wall.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Cannot target a non-Wall creature")
    void cannotTargetNonWall() {
        harness.addToBattlefield(player1, new AliBaba());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.RED, 1);

        UUID targetId = harness.getPermanentId(player2, "Grizzly Bears");

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, targetId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a Wall");
    }

    @Test
    @DisplayName("Cannot activate ability without enough mana")
    void cannotActivateWithoutMana() {
        harness.addToBattlefield(player1, new AliBaba());
        Permanent wall = harness.addToBattlefieldAndReturn(player2, new WallOfAir());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, wall.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can target a Wall that is already tapped")
    void canTargetAlreadyTappedWall() {
        harness.addToBattlefield(player1, new AliBaba());
        Permanent wall = harness.addToBattlefieldAndReturn(player2, new WallOfAir());
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, wall.getId());
        harness.passBothPriorities();

        harness.activateAbility(player1, 0, null, wall.getId());
        harness.passBothPriorities();

        assertThat(wall.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Can tap its controller's own Wall without tapping Ali Baba")
    void canTapOwnWallWithoutTappingAliBaba() {
        Permanent aliBaba = harness.addToBattlefieldAndReturn(player1, new AliBaba());
        Permanent wall = harness.addToBattlefieldAndReturn(player1, new WallOfAir());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, wall.getId());

        assertThat(wall.isTapped()).isFalse();
        assertThat(aliBaba.isTapped()).isFalse();

        harness.passBothPriorities();

        assertThat(wall.isTapped()).isTrue();
        assertThat(aliBaba.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can be activated while Ali Baba is tapped and summoning sick")
    void canActivateWhileTappedAndSummoningSick() {
        Permanent aliBaba = harness.addToBattlefieldAndReturn(player1, new AliBaba());
        aliBaba.tap();
        aliBaba.setSummoningSick(true);
        Permanent wall = harness.addToBattlefieldAndReturn(player2, new WallOfAir());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, wall.getId());
        harness.passBothPriorities();

        assertThat(wall.isTapped()).isTrue();
        assertThat(aliBaba.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Can tap two different Walls in the same turn")
    void canTapTwoWallsInOneTurn() {
        harness.addToBattlefield(player1, new AliBaba());
        Permanent firstWall = harness.addToBattlefieldAndReturn(player2, new WallOfAir());
        Permanent secondWall = harness.addToBattlefieldAndReturn(player2, new WallOfAir());
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, firstWall.getId());
        harness.activateAbility(player1, 0, null, secondWall.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(firstWall.isTapped()).isTrue();
        assertThat(secondWall.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Does not tap the target if it stops being a Wall before the ability resolves")
    void doesNotTapTargetThatStoppedBeingAWall() {
        harness.addToBattlefield(player1, new AliBaba());
        Permanent wall = harness.addToBattlefieldAndReturn(player2, new WallOfAir());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, wall.getId());
        changeWallToBear(wall);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(wall.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Taps a Bear once Ali Baba's text says Bear instead of Wall")
    void changedTextTapsTheNewCreatureType() {
        Permanent aliBaba = harness.addToBattlefieldAndReturn(player1, new AliBaba());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        changeWallToBear(aliBaba);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Changing Ali Baba's text does not change an ability already on the stack")
    void textChangeInResponseDoesNotAffectAbilityOnStack() {
        Permanent aliBaba = harness.addToBattlefieldAndReturn(player1, new AliBaba());
        Permanent wall = harness.addToBattlefieldAndReturn(player2, new WallOfAir());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, wall.getId());
        changeWallToBear(aliBaba);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(wall.isTapped()).isTrue();
    }

    @Test
    @DisplayName("An ability activated with changed text keeps that text after Ali Baba dies")
    void changedTextStaysOnAbilityAfterAliBabaDies() {
        Permanent aliBaba = harness.addToBattlefieldAndReturn(player1, new AliBaba());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        changeWallToBear(aliBaba);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, bears.getId());
        aliBaba.setMarkedDamage(1);
        harness.runStateBasedActions();
        harness.assertInGraveyard(player1, "Ali Baba");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(bears.isTapped()).isTrue();
    }

    private void changeWallToBear(Permanent target) {
        harness.setHand(player1, List.of(new ArtificialEvolution()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "WALL");
        harness.handleListChoice(player1, "BEAR");
    }

    @Test
    @DisplayName("The ability still taps the Wall if Ali Baba dies before it resolves")
    void abilityResolvesAfterAliBabaDies() {
        Permanent aliBaba = harness.addToBattlefieldAndReturn(player1, new AliBaba());
        Permanent wall = harness.addToBattlefieldAndReturn(player2, new WallOfAir());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, wall.getId());
        aliBaba.setMarkedDamage(1);
        harness.runStateBasedActions();
        harness.assertInGraveyard(player1, "Ali Baba");
        harness.passBothPriorities();

        assertThat(wall.isTapped()).isTrue();
    }
}
