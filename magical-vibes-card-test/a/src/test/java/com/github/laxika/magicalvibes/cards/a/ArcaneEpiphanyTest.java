package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FirdochCore;
import com.github.laxika.magicalvibes.cards.r.RuneclawBear;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArcaneEpiphany.class, AetherAdept.class, FirdochCore.class, RuneclawBear.class})
class ArcaneEpiphanyTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving draws three cards")
    void drawsThreeCards() {
        harness.setLibrary(player1, List.of(new RuneclawBear(), new RuneclawBear(), new RuneclawBear()));
        harness.castFromHand(player1, new ArcaneEpiphany(), "{3}{U}{U}");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        harness.assertInGraveyard(player1, "Arcane Epiphany");
    }

    @Test
    @DisplayName("Costs one less with a Wizard")
    void costsOneLessWithWizard() {
        harness.addToBattlefield(player1, new AetherAdept());
        harness.castFromHand(player1, new ArcaneEpiphany(), "{2}{U}{U}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Cannot cast for four mana without a Wizard")
    void cannotCastForFourManaWithoutWizard() {
        assertThatThrownBy(() -> harness.castFromHand(player1, new ArcaneEpiphany(), "{2}{U}{U}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("A noncreature Wizard you control reduces the cost")
    void noncreatureWizardReducesCost() {
        Permanent core = harness.addToBattlefieldAndReturn(player1, new FirdochCore());
        assertThat(gqs.isCreature(gd, core)).isFalse();

        harness.castFromHand(player1, new ArcaneEpiphany(), "{2}{U}{U}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A Wizard an opponent controls does not reduce the cost")
    void opposingWizardDoesNotReduceCost() {
        harness.addToBattlefield(player2, new AetherAdept());

        assertThatThrownBy(() -> harness.castFromHand(player1, new ArcaneEpiphany(), "{2}{U}{U}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("A creature that isn't a Wizard does not reduce the cost")
    void nonWizardCreatureDoesNotReduceCost() {
        harness.addToBattlefield(player1, new RuneclawBear());

        assertThatThrownBy(() -> harness.castFromHand(player1, new ArcaneEpiphany(), "{2}{U}{U}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Controlling several Wizards reduces the cost only once")
    void multipleWizardsOnlyReduceCostOnce() {
        harness.addToBattlefield(player1, new AetherAdept());
        harness.addToBattlefield(player1, new AetherAdept());

        harness.castFromHand(player1, new ArcaneEpiphany(), "{3}{U}{U}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("The reduction does not lower the blue mana requirement")
    void reductionDoesNotReplaceRequiredBlueMana() {
        harness.addToBattlefield(player1, new AetherAdept());

        assertThatThrownBy(() -> harness.castFromHand(player1, new ArcaneEpiphany(), "{3}{U}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }
}
