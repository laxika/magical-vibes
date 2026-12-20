package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ThaliaTheSurvivor.class, LightningBolt.class, GrizzlyBears.class})
class ThaliaTheSurvivorTest extends BaseCardTest {

    private void giveOpponentPriority() {
        harness.forceActivePlayer(player2);
        harness.forceStep(gd.currentStep);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Opponent's noncreature spell can't be cast without the extra {1}")
    void opponentNoncreatureSpellCostsMore() {
        harness.addToBattlefield(player1, new ThaliaTheSurvivor());
        giveOpponentPriority();
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Opponent pays the extra {1} to cast a noncreature spell")
    void opponentPaysExtra() {
        harness.addToBattlefield(player1, new ThaliaTheSurvivor());
        giveOpponentPriority();
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castInstant(player2, 0, player1.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Controller's own noncreature spells are not taxed")
    void controllerNotTaxed() {
        harness.addToBattlefield(player1, new ThaliaTheSurvivor());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Opponent's creature spells are not taxed")
    void opponentCreatureNotTaxed() {
        harness.addToBattlefield(player1, new ThaliaTheSurvivor());
        giveOpponentPriority();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        harness.castCreature(player2, 0);

        assertThat(gd.stack).hasSize(1);
    }
}
