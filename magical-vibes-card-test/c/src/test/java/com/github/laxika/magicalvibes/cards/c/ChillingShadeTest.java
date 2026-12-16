package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ChillingShade.class})
class ChillingShadeTest extends BaseCardTest {

    @Test
    @DisplayName("Snow mana gives Chilling Shade +1/+1 until end of turn")
    void snowManaBoostsSelf() {
        Permanent shade = addCreatureReady(player1, new ChillingShade());
        gd.playerManaPools.get(player1.getId()).add(ManaColor.COLORLESS, 1, ManaProvenance.of(ManaSourceTrait.SNOW));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, shade)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, shade)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getSourceManaTotal(ManaSourceTrait.SNOW)).isZero();
    }

    @Test
    @DisplayName("Chilling Shade can activate its snow boost multiple times in one turn")
    void snowBoostCanBeActivatedMultipleTimes() {
        Permanent shade = addCreatureReady(player1, new ChillingShade());
        gd.playerManaPools.get(player1.getId()).add(ManaColor.COLORLESS, 2, ManaProvenance.of(ManaSourceTrait.SNOW));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, shade)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, shade)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getSourceManaTotal(ManaSourceTrait.SNOW)).isZero();
    }

    @Test
    @DisplayName("Regular mana cannot pay the snow activation cost")
    void regularManaCannotPaySnowCost() {
        addCreatureReady(player1, new ChillingShade());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("The boost wears off at end of turn")
    void boostWearsOffAtEndOfTurn() {
        Permanent shade = addCreatureReady(player1, new ChillingShade());
        gd.playerManaPools.get(player1.getId()).add(ManaColor.COLORLESS, 1, ManaProvenance.of(ManaSourceTrait.SNOW));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, shade)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, shade)).isZero();
    }

    @Test
    @DisplayName("Colored snow mana can pay the snow activation cost")
    void coloredSnowManaPaysForBoost() {
        Permanent shade = addCreatureReady(player1, new ChillingShade());
        gd.playerManaPools.get(player1.getId()).add(ManaColor.WHITE, 1, ManaProvenance.of(ManaSourceTrait.SNOW));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, shade)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, shade)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getSourceManaTotal(ManaSourceTrait.SNOW)).isZero();
    }

    @Test
    @DisplayName("A tapped Shade with summoning sickness can activate its boost")
    void tappedSummoningSickShadeCanBoost() {
        Permanent shade = addCreatureReady(player1, new ChillingShade());
        shade.setSummoningSick(true);
        shade.tap();
        gd.playerManaPools.get(player1.getId()).add(ManaColor.COLORLESS, 1, ManaProvenance.of(ManaSourceTrait.SNOW));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, shade)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, shade)).isEqualTo(1);
        assertThat(shade.isTapped()).isTrue();
    }

}
