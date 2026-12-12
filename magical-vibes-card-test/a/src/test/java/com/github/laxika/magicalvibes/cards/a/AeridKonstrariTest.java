package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AeridKonstrari.class, Ornithopter.class})
class AeridKonstrariTest extends BaseCardTest {

    private long heartwoods() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Heartwood"))
                .count();
    }

    @Test
    @DisplayName("Creates a Heartwood token when it enters")
    void createsHeartwoodOnEnter() {
        harness.setHand(player1, List.of(new AeridKonstrari()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Aerid Konstrari");
        assertThat(heartwoods()).isEqualTo(1);
    }

    @Test
    @DisplayName("Creates a Heartwood token when it dies")
    void createsHeartwoodOnDeath() {
        Permanent aerid = harness.addToBattlefieldAndReturn(player1, new AeridKonstrari());
        aerid.setMarkedDamage(4);

        harness.forceActivePlayer(player1);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Aerid Konstrari");
        assertThat(heartwoods()).isEqualTo(1);
    }

    @Test
    @DisplayName("Activated ability creates a Heartwood, then pumps power by the artifacts you control including it")
    void activatedAbilityCreatesTokenThenPumps() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent aerid = harness.addToBattlefieldAndReturn(player1, new AeridKonstrari());
        harness.addToBattlefield(player1, new Ornithopter());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(heartwoods()).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, aerid)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, aerid)).isEqualTo(4);
    }

    @Test
    @DisplayName("Power boost wears off at end of turn")
    void boostWearsOff() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent aerid = harness.addToBattlefieldAndReturn(player1, new AeridKonstrari());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, aerid)).isEqualTo(6);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, aerid)).isEqualTo(5);
    }
}
