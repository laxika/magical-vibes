package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.d.DarksteelMyr;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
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

@CardUsed({ProphesiedEnd.class, GrizzlyBears.class, DarksteelMyr.class, Plains.class})
class ProphesiedEndTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys a non-attacking creature and its controller draws a card")
    void nonAttackingCreatureControllerDraws() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player2, List.of(new Plains()));

        cast(bears);

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertInHand(player2, "Plains");
    }

    @Test
    @DisplayName("Destroys an attacking creature without its controller drawing")
    void attackingCreatureNoDraw() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        bears.setAttacking(true);
        harness.setLibrary(player2, List.of(new Plains()));
        harness.setHand(player2, List.of());

        cast(bears);

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Controller of a surviving non-attacking creature still draws")
    void indestructibleNonAttackerStillDraws() {
        Permanent myr = harness.addToBattlefieldAndReturn(player2, new DarksteelMyr());
        harness.setLibrary(player2, List.of(new Plains()));

        cast(myr);

        harness.assertOnBattlefield(player2, "Darksteel Myr");
        harness.assertInHand(player2, "Plains");
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNoncreature() {
        Permanent plains = harness.addToBattlefieldAndReturn(player2, new Plains());
        harness.setHand(player1, List.of(new ProphesiedEnd()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, plains.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void cast(Permanent target) {
        harness.setHand(player1, List.of(new ProphesiedEnd()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();
    }
}
