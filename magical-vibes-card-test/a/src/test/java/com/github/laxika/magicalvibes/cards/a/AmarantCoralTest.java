package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed(AmarantCoral.class)
class AmarantCoralTest extends BaseCardTest {

    @Test
    @DisplayName("Amarant Coral must attack each combat if able")
    void mustAttackWhenAble() {
        addCreatureReady(player1, new AmarantCoral());

        assertThatThrownBy(() -> declareAttackers(List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must attack");
    }

    @Test
    @DisplayName("Combat damage is dealt to each other opponent")
    void damagesEachOtherOpponent() {
        Player player3 = harness.addOpponent("Charlie");
        harness.setLife(player2, 20);
        addCreatureReady(player1, new AmarantCoral());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(15);
        assertThat(gd.getLife(player3.getId())).isEqualTo(15);
    }
}
