package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GuerrillaTactics;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AgentOfStromgald.class, GuerrillaTactics.class})
class AgentOfStromgaldTest extends BaseCardTest {

    @Test
    @DisplayName("{R}: Add {B} converts one red mana into one black mana without using the stack")
    void redManaBecomesBlackMana() {
        harness.addToBattlefield(player1, new AgentOfStromgald());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        // Mana ability — never uses the stack (CR 605.3b).
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot activate without red mana available")
    void cannotActivateWithoutRedMana() {
        harness.addToBattlefield(player1, new AgentOfStromgald());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Black mana cannot pay the red activation cost")
    void cannotActivateWithOnlyBlackMana() {
        harness.addToBattlefield(player1, new AgentOfStromgald());
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
    }

    @Test
    @DisplayName("The ability does not require tapping, so it can be activated repeatedly")
    void repeatableWithoutTapping() {
        harness.addToBattlefield(player1, new AgentOfStromgald());
        harness.addMana(player1, ManaColor.RED, 3);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("A tapped, summoning-sick Agent can still convert mana")
    void activatesWhileTappedAndSummoningSick() {
        Permanent agent = harness.addToBattlefieldAndReturn(player1, new AgentOfStromgald());
        agent.setSummoningSick(true);
        agent.tap();
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(agent.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Activating with a spell on the stack adds the mana at once and leaves the spell waiting")
    void activatesWithSpellOnStack() {
        harness.addToBattlefield(player1, new AgentOfStromgald());
        harness.setHand(player1, List.of(new GuerrillaTactics()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castInstant(player1, 0, player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(GuerrillaTactics.class);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Mana is paid and produced by the Agent's controller")
    void convertsManaForOpponentController() {
        harness.addToBattlefield(player2, new AgentOfStromgald());
        harness.addMana(player2, ManaColor.RED, 1);

        harness.activateAbility(player2, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
        assertThat(gd.stack).isEmpty();
    }
}
