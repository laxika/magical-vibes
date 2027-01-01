package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IsamaruHoundOfKonda;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({EsquireOfTheKing.class, GrizzlyBears.class, IsamaruHoundOfKonda.class})
class EsquireOfTheKingTest extends BaseCardTest {

    @Test
    @DisplayName("A legendary creature reduces the activation cost and the ability boosts your creatures")
    void legendaryCreatureReducesCostAndBoostsOwnCreatures() {
        Permanent esquire = addCreatureReady(player1, new EsquireOfTheKing());
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new IsamaruHoundOfKonda());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());

        addReducedAbilityMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, esquire)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, esquire)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, ownCreature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, ownCreature)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, opponentCreature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opponentCreature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Without a legendary creature the unreduced activation cost is required")
    void legendaryCreatureIsRequiredForReducedCost() {
        addCreatureReady(player1, new EsquireOfTheKing());
        addReducedAbilityMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("The team boost wears off at end of turn")
    void boostWearsOffAtEndOfTurn() {
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new EsquireOfTheKing());
        addCreatureReady(player1, new IsamaruHoundOfKonda());

        addReducedAbilityMana();
        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, ownCreature)).isEqualTo(3);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, ownCreature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, ownCreature)).isEqualTo(2);
    }

    private void addReducedAbilityMana() {
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }
}
