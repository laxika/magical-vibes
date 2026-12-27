package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.cards.d.DesperatePlea;
import com.github.laxika.magicalvibes.cards.f.FinalShowdown;
import com.github.laxika.magicalvibes.cards.f.FireMagic;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FreeCastChecksTest {

    @Nested
    @DisplayName("The mana a spree or tiered cost asks for the chosen modes")
    class ModeCostMana {

        @Test
        @DisplayName("A spree cost asks for each chosen mode's cost")
        void spreeAddsEachChosenMode() {
            assertThat(FreeCastChecks.modeCostMana(new FinalShowdown().getCastingCosts(), List.of(0, 2)))
                    .isEqualTo("{1}{3}{W}{W}");
        }

        @Test
        @DisplayName("A tiered cost asks for the chosen tier's cost")
        void tieredAsksForTheChosenTier() {
            assertThat(FreeCastChecks.modeCostMana(new FireMagic().getCastingCosts(), List.of(1)))
                    .isEqualTo("{2}");
        }

        @Test
        @DisplayName("A spell without a mode-priced cost asks for nothing")
        void otherCostsAskForNothing() {
            assertThat(FreeCastChecks.modeCostMana(new DesperatePlea().getCastingCosts(), List.of(0)))
                    .isEmpty();
        }
    }
}
