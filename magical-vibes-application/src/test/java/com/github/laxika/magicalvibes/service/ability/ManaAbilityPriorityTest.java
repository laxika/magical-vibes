package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.cards.f.Forcefield;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.w.WhiteLotusTile;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** A player who activates a mana ability with priority receives priority afterwards (CR 117.3c). */
class ManaAbilityPriorityTest extends BaseCardTest {

    /** Player 1 has passed priority in their own upkeep, in which neither player has an auto-stop. */
    @BeforeEach
    void givePlayer2PriorityInPlayer1sUpkeep() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new WhiteLotusTile());
        harness.addToBattlefield(player2, new Forcefield());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        gd.priorityPassedBy.add(player1.getId());
    }

    @Test
    @DisplayName("Choosing the color of a mana ability's mana leaves its controller with priority to spend it")
    void colorChoiceKeepsPriority() {
        harness.activateAbility(player2, 1, null, null);
        harness.handleListChoice(player2, "WHITE");

        assertThat(gd.currentStep).isEqualTo(TurnStep.UPKEEP);
        assertThat(gd.currentPriorityPlayerId()).isEqualTo(player2.getId());
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.WHITE)).isEqualTo(1);

        harness.activateAbility(player2, 2, null, null);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard()).isInstanceOf(Forcefield.class));
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.WHITE)).isZero();
    }
}
