package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TraxosAcademyGuardian.class, Shock.class, GrizzlyBears.class})
class TraxosAcademyGuardianTest extends BaseCardTest {

    @Test
    @DisplayName("Costs {2} less after casting a noncreature spell this turn")
    void reducedAfterNoncreatureSpell() {
        harness.setHand(player1, List.of(new Shock(), new TraxosAcademyGuardian()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        resolveAllTriggers();
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Traxos, Academy Guardian")).isEqualTo(1);
    }

    @Test
    @DisplayName("Full cost required without a noncreature spell cast this turn")
    void fullCostWithoutNoncreatureSpell() {
        harness.setHand(player1, List.of(new TraxosAcademyGuardian()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Casting a creature spell does not enable the reduction")
    void creatureSpellDoesNotReduce() {
        harness.setHand(player1, List.of(new GrizzlyBears(), new TraxosAcademyGuardian()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Prowess gives +1/+1 when its controller casts a noncreature spell")
    void prowessBoost() {
        Permanent traxos = harness.addToBattlefieldAndReturn(player1, new TraxosAcademyGuardian());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, traxos)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, traxos)).isEqualTo(6);
    }
}
