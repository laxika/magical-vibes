package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({VelukanDragon.class, GrizzlyBears.class})
class VelukanDragonTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking rolls a d6 and grants power equal to the result minus one")
    void attackRollBoostsByResultMinusOne() {
        harness.forceDieRolls(6);
        Permanent dragon = addCreatureReady(player1, new VelukanDragon());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, dragon)).isEqualTo(10);
    }

    @Test
    @DisplayName("Blocking also rolls a d6 and grants the same temporary boost")
    void blockRollBoostsByResultMinusOne() {
        harness.forceDieRolls(4);
        Permanent dragon = addCreatureReady(player1, new VelukanDragon());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        resolveCombat(player2);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, dragon)).isEqualTo(8);
    }

    @Test
    @DisplayName("A roll of one grants no power")
    void minimumRollGrantsNoPower() {
        harness.forceDieRolls(1);
        Permanent dragon = addCreatureReady(player1, new VelukanDragon());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, dragon)).isEqualTo(5);
    }

    @Test
    void boostWearsOffAtCleanup() {
        harness.forceDieRolls(6);
        Permanent dragon = addCreatureReady(player1, new VelukanDragon());

        declareAttackers(List.of(0));
        resolveAllTriggers();
        assertThat(gqs.getEffectivePower(gd, dragon)).isEqualTo(10);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, dragon)).isEqualTo(5);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5, 6})
    void eachRollBoostsCombatDamageWithoutChangingToughness(int result) {
        harness.forceDieRolls(result);
        Permanent dragon = addCreatureReady(player1, new VelukanDragon());

        declareAttackers(List.of(0));
        resolveAllTriggers();
        resolveCombat();

        assertThat(gqs.getEffectivePower(gd, dragon)).isEqualTo(4 + result);
        assertThat(gqs.getEffectiveToughness(gd, dragon)).isEqualTo(5);
        harness.assertLife(player2, 16 - result);
    }
}
