package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ScreechingSoulbreaker.class, GrizzlyBears.class})
class ScreechingSoulbreakerTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking deals 1 damage to each opponent and gains its controller 1 life")
    void attackDrainsOne() {
        addCreatureReady(player1, new ScreechingSoulbreaker());
        int opponentLife = gd.getLife(player2.getId());
        int controllerLife = gd.getLife(player1.getId());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        // 1 from the trigger plus 1 combat damage
        assertThat(gd.getLife(player2.getId())).isEqualTo(opponentLife - 2);
        assertThat(gd.getLife(player1.getId())).isEqualTo(controllerLife + 1);
    }

    @Test
    @DisplayName("Does not trigger when another creature attacks")
    void otherAttackerDoesNotTrigger() {
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new ScreechingSoulbreaker());
        int opponentLife = gd.getLife(player2.getId());
        int controllerLife = gd.getLife(player1.getId());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.getLife(player2.getId())).isEqualTo(opponentLife - 2);
        assertThat(gd.getLife(player1.getId())).isEqualTo(controllerLife);
    }
}
