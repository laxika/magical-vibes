package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.d.DesperatePlea;
import com.github.laxika.magicalvibes.cards.f.FinalShowdown;
import com.github.laxika.magicalvibes.cards.f.FireMagic;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExileFreeCastQueueSupportTest {

    @Nested
    @DisplayName("The mana a spree or tiered cost asks for the chosen modes")
    class ModeCostMana {

        @Test
        @DisplayName("A spree cost asks for each chosen mode's cost")
        void spreeAddsEachChosenMode() {
            assertThat(ExileFreeCastQueueSupport.modeCostMana(new FinalShowdown().getCastingCosts(), List.of(0, 2)))
                    .isEqualTo("{1}{3}{W}{W}");
        }

        @Test
        @DisplayName("A tiered cost asks for the chosen tier's cost")
        void tieredAsksForTheChosenTier() {
            assertThat(ExileFreeCastQueueSupport.modeCostMana(new FireMagic().getCastingCosts(), List.of(1)))
                    .isEqualTo("{2}");
        }

        @Test
        @DisplayName("A spell without a mode-priced cost asks for nothing")
        void otherCostsAskForNothing() {
            assertThat(ExileFreeCastQueueSupport.modeCostMana(new DesperatePlea().getCastingCosts(), List.of(0)))
                    .isEmpty();
        }
    }

    @Nested
    @DisplayName("Casting costs with a mode-priced cost replaced by its mana")
    class PricedModeCosts {

        @Test
        @DisplayName("A spree cost becomes the mana of the chosen modes")
        void spreeBecomesItsMana() {
            List<CardEffect> priced = ExileFreeCastQueueSupport.pricedModeCosts(
                    new FinalShowdown().getCastingCosts(), List.of(1));

            assertThat(priced).containsExactly(new PayManaCost("{1}"));
        }

        @Test
        @DisplayName("A tier that costs nothing leaves no cost")
        void freeTierLeavesNoCost() {
            assertThat(ExileFreeCastQueueSupport.pricedModeCosts(new FireMagic().getCastingCosts(), List.of(0)))
                    .isEmpty();
        }

        @Test
        @DisplayName("Costs that aren't priced by mode are kept")
        void otherCostsAreKept() {
            DesperatePlea desperatePlea = new DesperatePlea();

            assertThat(ExileFreeCastQueueSupport.pricedModeCosts(desperatePlea.getCastingCosts(), List.of(0)))
                    .containsExactlyElementsOf(desperatePlea.getCastingCosts());
        }
    }
}
