package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.testutil.ManaPools;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link ManaCost}, focused on correctly handling multi-{X} costs
 * such as White Sun's Zenith ({X}{X}{X}{W}), where the chosen X is multiplied by
 * the number of {X} symbols to determine the actual generic mana that must be paid.
 */
class ManaCostTest {

    private static final ManaSpendContext ANY_COLOR = ManaSpendContext.NONE
            .withSpending(AnyManaSpending.AS_THOUGH_ANY_COLOR);
    private static final ManaSpendContext WHITE_AS_RED = ManaSpendContext.NONE.withPermissions(
            new ManaSpendPermissions(true, false, false, AnyManaSpending.NONE, false, false));

    @Test
    @DisplayName("Artifact-restricted mana pays colored and generic costs with a cost increase when accepted")
    void artifactRestrictedManaPaysColoredAndGenericCostsWithModifiers() {
        ManaPool pool = new ManaPool();
        new ManaRestriction.ArtifactSpells().applyTo(pool, ManaColor.BLUE, 3);
        ManaCost cost = new ManaCost("{1}{U}");
        ManaSpendContext accepting = ManaSpendContext.NONE
                .acceptingRestrictions(Set.of(new ManaRestriction.ArtifactSpells()));

        assertThat(cost.canPay(pool, accepting, 0, 1)).isTrue();
        cost.pay(pool, accepting, 0, 1);

        assertThat(pool.getTotalAllMana()).isZero();
    }


    @Test
    void virtualManaTotalIsCorrectedOnlyOnceForPayment() {
        VirtualManaPool pool = new VirtualManaPool();
        pool.add(ManaColor.RED, 1);
        pool.add(ManaColor.GREEN, 1);
        pool.addFlexibleOvercount(1);

        assertThat(new ManaCost("{R}").canPay(pool)).isTrue();
        assertThat(new ManaCost("{R}{G}").canPay(pool)).isFalse();
        assertThat(new ManaCost("{X}{R}").canPay(pool, ManaSpendContext.NONE, 0, 0)).isTrue();
        assertThat(new ManaCost("{X}{R}").canPay(pool, ManaSpendContext.NONE, 1, 0)).isFalse();
    }

    @Test
    @DisplayName("Cumulative-upkeep-only mana pays a cumulative upkeep cost and no other")
    void cumulativeUpkeepManaContributesToThePaymentTotal() {
        ManaPool pool = new ManaPool();
        new ManaRestriction.CumulativeUpkeepCosts().applyTo(pool, ManaColor.BLUE, 1);
        new ManaRestriction.CumulativeUpkeepCosts().applyTo(pool, ManaColor.COLORLESS, 1);
        ManaCost upkeep = new ManaCost("{1}{U}", true);

        assertThat(new ManaCost("{1}{U}").canPay(pool)).isFalse();
        assertThat(upkeep.canPay(pool)).isTrue();
        assertThat(upkeep.canPay(pool, ManaSpendContext.NONE, 0, 0)).isTrue();
        upkeep.pay(pool, ManaSpendContext.NONE, 0);
        assertThat(pool.getTotalAllMana()).isZero();
    }

    @Nested
    @DisplayName("Mana that can't be spent to cast nonartifact spells")
    class NonartifactSpellProhibitedMana {

        @Test
        @DisplayName("Pays a resolution-time cost, which plain spell payment can't")
        void paysResolutionCost() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.NonartifactSpellsProhibited().applyTo(pool, ManaColor.BLUE, 1);
            pool.add(ManaColor.COLORLESS, 2);
            ManaCost cost = new ManaCost("{3}");

            assertThat(cost.canPay(pool)).isFalse();
            assertThat(cost.canPayResolutionCost(pool)).isTrue();

            cost.payResolutionCost(pool);

            assertThat(pool.getTotalAllMana()).isZero();
            assertThat(pool.getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.BLUE)).isZero();
        }

        @Test
        @DisplayName("Unspent mana stays restricted after a resolution-time payment")
        void unspentManaStaysRestricted() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.NonartifactSpellsProhibited().applyTo(pool, ManaColor.BLUE, 2);

            new ManaCost("{1}").payResolutionCost(pool);

            assertThat(pool.get(ManaColor.BLUE)).isZero();
            assertThat(pool.getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
            assertThat(new ManaCost("{1}").canPay(pool)).isFalse();
        }

        @Test
        @DisplayName("Artifact-spell-or-ability-only mana can't pay a resolution-time cost")
        void artifactSpellOrAbilityManaCannotPayResolutionCost() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.ArtifactSpellsOrAbilities().applyTo(pool, ManaColor.BLUE, 1);

            assertThat(new ManaCost("{1}").canPayResolutionCost(pool)).isFalse();
        }

        @Test
        @DisplayName("An artifact spell spends artifact-spell-or-ability-only mana before the broader mana")
        void artifactSpellSpendsNarrowerManaFirst() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.ArtifactSpellsOrAbilities().applyTo(pool, ManaColor.BLUE, 1);
            new ManaRestriction.NonartifactSpellsProhibited().applyTo(pool, ManaColor.BLUE, 1);

            new ManaCost("{1}").pay(pool, ManaSpendContext.NONE.acceptingRestrictions(Set.of(
                    new ManaRestriction.ArtifactSpellsOrAbilities(), new ManaRestriction.NonartifactSpellsProhibited())),
                    0);

            assertThat(pool.getRestrictedMana(ManaRestriction.ArtifactSpellsOrAbilities.class::isInstance, ManaColor.BLUE)).isZero();
            assertThat(pool.getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        }

        @Test
        @DisplayName("An ability payment spends the narrower mana and keeps the mana that also pays other costs")
        void abilityPaymentKeepsBroaderMana() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.ArtifactSpellsOrAbilities().applyTo(pool, ManaColor.BLUE, 1);
            new ManaRestriction.NonartifactSpellsProhibited().applyTo(pool, ManaColor.BLUE, 1);

            new ManaCost("{1}").pay(pool, ManaSpendContext.of(ManaSpendContext.Purpose.ABILITY), 0);

            assertThat(pool.getRestrictedMana(ManaRestriction.ArtifactSpellsOrAbilities.class::isInstance, ManaColor.BLUE)).isZero();
            assertThat(pool.getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Resolution-time cost payment")
    class ResolutionCostPayment {

        @Test
        @DisplayName("Powerstone and Thran Turbine mana pay a resolution-time cost")
        void powerstoneAndSpellProhibitedManaPay() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Powerstone(true).applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaRestriction.SpellsProhibited().applyTo(pool, ManaColor.COLORLESS, 2);
            ManaCost cost = new ManaCost("{3}");

            assertThat(cost.canPay(pool)).isFalse();
            assertThat(cost.canPayResolutionCost(pool)).isTrue();

            cost.payResolutionCost(pool);

            assertThat(pool.getTotalAllMana()).isZero();
            assertThat(ManaPools.count(pool, unit -> unit.color() == ManaColor.COLORLESS
                    && unit.expiry() == ManaExpiry.END_OF_TURN
                    && unit.restriction() instanceof ManaRestriction.NonartifactSpellsProhibited)).isZero();
        }

        @Test
        @DisplayName("Spend-only-on-abilities mana can't pay a resolution-time cost")
        void abilityOnlyManaCannotPay() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Abilities().applyTo(pool, ManaColor.COLORLESS, 1);

            assertThat(new ManaCost("{1}").canPayResolutionCost(pool)).isFalse();
            assertThat(new ManaCost("{X}").calculateMaxXForResolutionCost(pool)).isZero();
        }

        @Test
        @DisplayName("A resolution-time {X} counts Powerstone mana and spends it before regular mana")
        void xPaymentUsesPowerstoneMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS, 1);
            new ManaRestriction.Powerstone().applyTo(pool, ManaColor.COLORLESS, 2);
            new ManaRestriction.Abilities().applyTo(pool, ManaColor.COLORLESS, 1);
            ManaCost cost = new ManaCost("{X}");

            assertThat(cost.calculateMaxXForResolutionCost(pool)).isEqualTo(3);

            cost.payResolutionCost(pool, ManaSpendContext.NONE, 2);

            assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(1);
            assertThat(pool.getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isZero();
            assertThat(pool.getRestrictedMana(r -> r instanceof ManaRestriction.Abilities || r instanceof ManaRestriction.SpellsProhibited, ManaColor.COLORLESS)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Special-action payment")
    class SpecialActionPayment {

        @Test
        @DisplayName("Mana barred only from casting (nonartifact) spells pays a special action")
        void spellProhibitedManaPaysSpecialAction() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.NonartifactSpellsProhibited().applyTo(pool, ManaColor.BLUE, 1);
            new ManaRestriction.SpellsProhibited().applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaRestriction.Powerstone().applyTo(pool, ManaColor.COLORLESS, 1);
            ManaCost cost = new ManaCost("{3}");

            assertThat(cost.canPay(pool)).isFalse();
            assertThat(cost.canPayForSpecialAction(pool, ManaSpendContext.NONE)).isTrue();

            cost.payForSpecialAction(pool, ManaSpendContext.NONE);

            assertThat(pool.getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Spend-only-on-abilities and artifact-spell-or-ability mana can't pay a special action")
        void narrowerRestrictedManaCannotPaySpecialAction() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Abilities().applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaRestriction.ArtifactSpellsOrAbilities().applyTo(pool, ManaColor.BLUE, 1);

            assertThat(new ManaCost("{1}").canPayForSpecialAction(pool, ManaSpendContext.NONE)).isFalse();
        }

        @Test
        @DisplayName("Restricted mana is spent before regular mana and the rest returns to its bucket")
        void restrictedManaSpentFirst() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS, 1);
            new ManaRestriction.Abilities().applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaRestriction.SpellsProhibited().applyTo(pool, ManaColor.COLORLESS, 2);

            new ManaCost("{1}").payForSpecialAction(pool, ManaSpendContext.NONE);

            assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(1);
            assertThat(pool.getRestrictedMana(r -> r instanceof ManaRestriction.Abilities || r instanceof ManaRestriction.SpellsProhibited, ManaColor.COLORLESS)).isEqualTo(2);
            assertThat(pool.getRestrictedMana(ManaRestriction.SpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
        }

        @Test
        @DisplayName("Persistent Powerstone mana is kept over Powerstone mana that drains")
        void persistentPowerstoneManaKept() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Powerstone(false).applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaRestriction.Powerstone(true).applyTo(pool, ManaColor.COLORLESS, 1);

            new ManaCost("{1}").payForSpecialAction(pool, ManaSpendContext.NONE);

            assertThat(pool.getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
            assertThat(ManaPools.count(pool, unit -> unit.color() == ManaColor.COLORLESS
                    && unit.expiry() == ManaExpiry.END_OF_TURN
                    && unit.restriction() instanceof ManaRestriction.NonartifactSpellsProhibited)).isEqualTo(1);
        }

        @Test
        @DisplayName("An ability payment keeps the mana that could also pay a special action")
        void abilityPaymentKeepsSpellProhibitedMana() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Abilities().applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaRestriction.SpellsProhibited().applyTo(pool, ManaColor.COLORLESS, 1);

            new ManaCost("{1}").pay(pool, ManaSpendContext.of(ManaSpendContext.Purpose.ABILITY), 0);

            assertThat(pool.getRestrictedMana(r -> r instanceof ManaRestriction.Abilities || r instanceof ManaRestriction.SpellsProhibited, ManaColor.COLORLESS)).isEqualTo(1);
            assertThat(pool.getRestrictedMana(ManaRestriction.SpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Snow mana color permission")
    class SnowManaColorPermission {

        @Test
        void snowColorlessManaCanPayAColoredAndGenericCostWhenPermitted() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS, 2, ManaProvenance.of(ManaSourceTrait.SNOW));
            ManaSpendContext snowAsAnyColor = ManaSpendContext.NONE
                    .withPermissions(ManaSpendPermissions.snowManaAsAnyColor());
            ManaCost cost = new ManaCost("{1}{G}");

            assertThat(cost.canPay(pool, snowAsAnyColor, 0, 0)).isTrue();

            cost.pay(pool, snowAsAnyColor, 0, 0);

            assertThat(pool.getTotalAllMana()).isZero();
        }
    }

    @Nested
    @DisplayName("Paying from mana of particular sources")
    class SourceSpecificPayments {

        @Test
        @DisplayName("An {S} symbol spends snow mana and the rest of the cost spends other mana first")
        void snowSymbolKeepsSnowManaForTheRest() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 2, ManaProvenance.of(ManaSourceTrait.SNOW));
            pool.add(ManaColor.GREEN, 1);

            pool.beginSpendLog();
            new ManaCost("{S}{G}").pay(pool, ManaSpendContext.NONE, 0);
            ManaPayment spent = pool.endSpendLog();

            assertThat(spent.count(ManaSourceTrait.SNOW)).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.SNOW, ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("Can't pay an {S} symbol without snow mana")
        void snowSymbolNeedsSnowMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 2);

            assertThat(new ManaCost("{S}").canPay(pool, 0)).isFalse();
        }

        @Test
        @DisplayName("Creatures tapped for convoke pay the generic mana beside an {S} symbol, never the symbol itself")
        void convokeLeavesSnowSymbolToSnowMana() {
            ManaCost cost = new ManaCost("{1}{S}");
            ManaPool ordinary = new ManaPool();
            ordinary.add(ManaColor.GREEN, 2);
            ManaPool snow = new ManaPool();
            snow.add(ManaColor.GREEN, 1, ManaProvenance.of(ManaSourceTrait.SNOW));
            snow.add(ManaColor.RED, 1);
            // A permission to spend mana as another color takes the payment through the search of every assignment.
            ManaSpendContext searched = ManaSpendContext.NONE
                    .withPermissions(ManaSpendPermissions.snowManaAsAnyColor());

            for (ManaSpendContext context : List.of(ManaSpendContext.NONE, searched)) {
                assertThat(cost.canPayWithConvoke(ordinary, context, 0, List.of(ManaColor.GREEN))).isFalse();
                assertThat(cost.canPayWithConvokeOfAny(ordinary, context, 0,
                        List.of(ManaColor.GREEN, ManaColor.GREEN))).isFalse();
                assertThat(cost.canPayWithConvoke(snow, context, 0, List.of(ManaColor.GREEN))).isTrue();
            }

            cost.payWithConvoke(snow, ManaSpendContext.NONE, 0, List.of(ManaColor.GREEN));

            assertThat(snow.getSourceMana(ManaSourceTrait.SNOW, ManaColor.GREEN)).isZero();
            assertThat(snow.get(ManaColor.RED)).isEqualTo(1);
        }

        @Test
        @DisplayName("A cost payable only with basic-land mana spends only mana from basic lands")
        void basicLandOnlyPaymentSpendsBasicLandMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 2);
            pool.add(ManaColor.RED, 2, ManaProvenance.of(ManaSourceTrait.BASIC_LAND, ManaSourceTrait.SNOW));
            ManaCost cost = new ManaCost("{1}{R}");

            assertThat(cost.canPayBasicLandOnly(pool, ManaSpendContext.NONE, 0, 0)).isTrue();
            pool.beginSpendLog();
            cost.payBasicLandOnly(pool, ManaSpendContext.NONE, 0, 0);
            ManaPayment spent = pool.endSpendLog();

            assertThat(pool.getSourceManaTotal(ManaSourceTrait.BASIC_LAND)).isZero();
            assertThat(pool.get(ManaColor.RED)).isEqualTo(2);
            assertThat(spent.count(ManaSourceTrait.SNOW)).isEqualTo(2);
            assertThat(cost.canPayBasicLandOnly(pool, ManaSpendContext.NONE, 0, 0)).isFalse();
        }

        @Test
        @DisplayName("A cost payable only with creature mana spends only mana from creatures")
        void creatureOnlyPaymentSpendsCreatureMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 2);
            pool.add(ManaColor.GREEN, 1, ManaProvenance.of(ManaSourceTrait.CREATURE));
            pool.add(ManaColor.WHITE, 1, ManaProvenance.of(ManaSourceTrait.CREATURE));
            ManaCost cost = new ManaCost("{1}{G}");

            assertThat(cost.canPayCreatureOnly(pool, ManaSpendContext.NONE, 0)).isTrue();
            cost.payCreatureOnly(pool, ManaSpendContext.NONE, 0);

            assertThat(pool.getSourceManaTotal(ManaSourceTrait.CREATURE)).isZero();
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(2);
            assertThat(pool.get(ManaColor.WHITE)).isZero();
        }

        @Test
        @DisplayName("A legendary-source symbol spends mana from a legendary source")
        void legendarySourceSymbolSpendsLegendaryMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLUE, 1);
            pool.add(ManaColor.BLUE, 1, ManaProvenance.of(ManaSourceTrait.LEGENDARY));
            ManaCost cost = new ManaCost("{L}{U}");

            assertThat(cost.canPay(pool, 0)).isTrue();
            cost.pay(pool, ManaSpendContext.NONE, 0);

            assertThat(pool.getTotal()).isZero();
            pool.add(ManaColor.BLUE, 2);
            assertThat(cost.canPay(pool, 0)).isFalse();
        }

        @Test
        @DisplayName("A cost written out as mana symbols keeps its legendary-source and snow symbols")
        void writtenOutCostKeepsSourceSymbols() {
            assertThat(new ManaCost("{2}{G}{S}{L}{L}").toManaCostString()).isEqualTo("{2}{G}{S}{L}{L}");
            assertThat(new ManaCost("{L}").toManaCostString()).isEqualTo("{L}");
        }

        @Test
        @DisplayName("Mana spent as though it were red is recorded as the white Treasure mana it is (CR 609.4b)")
        void whiteSpentAsRedIsRecordedAsWhite() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1, ManaProvenance.of(ManaSourceTrait.TREASURE));
            pool.beginSpendLog();
            new ManaCost("{R}").pay(pool, WHITE_AS_RED, 0, 0);
            ManaPayment spent = pool.endSpendLog();

            assertThat(spent.units()).containsExactly(Map.entry(
                    ManaUnit.of(ManaColor.WHITE, ManaProvenance.of(ManaSourceTrait.TREASURE)), 1));
        }
    }

    @Nested
    @DisplayName("X-symbol counting")
    class XSymbolCounting {

        @Test
        void costWithoutXReportsZeroXSymbols() {
            ManaCost cost = new ManaCost("{2}{W}{W}");
            assertThat(cost.hasX()).isFalse();
            assertThat(cost.getXSymbolCount()).isZero();
        }

        @Test
        void singleXReportsOneXSymbol() {
            ManaCost cost = new ManaCost("{X}{R}");
            assertThat(cost.hasX()).isTrue();
            assertThat(cost.getXSymbolCount()).isEqualTo(1);
        }

        @Test
        void doubleXReportsTwoXSymbols() {
            ManaCost cost = new ManaCost("{X}{X}{R}");
            assertThat(cost.hasX()).isTrue();
            assertThat(cost.getXSymbolCount()).isEqualTo(2);
        }

        @Test
        void whiteSunsZenithReportsThreeXSymbols() {
            ManaCost cost = new ManaCost("{X}{X}{X}{W}");
            assertThat(cost.hasX()).isTrue();
            assertThat(cost.getXSymbolCount()).isEqualTo(3);
        }
    }

    @Test
    void coloredOnlyReductionDoesNotReduceUnmatchedGenericMana() {
        ManaCost cost = new ManaCost("{2}{R}");

        ManaCost reduced = cost.reducedByColoredOnly(new ManaCost("{B}{R}"));

        assertThat(reduced.getGenericCost()).isEqualTo(2);
        assertThat(reduced.getColoredCosts()).doesNotContainKey(ManaColor.RED);
    }

    @Test
    void coloredReductionReducesMatchingPhyrexianSymbolAndExcessReducesGeneric() {
        ManaCost cost = new ManaCost("{2}{W/P}");

        ManaCost reduced = cost.reducedBy(new ManaCost("{W}{U}"));

        assertThat(reduced.getPhyrexianManaCount()).isZero();
        assertThat(reduced.getGenericCost()).isEqualTo(1);
    }

    @Test
    void colorReductionFallsToGenericOnceItsPhyrexianSymbolIsSetAsideForLife() {
        ManaCost cost = new ManaCost("{2}{W/P}{U/P}");

        ManaCost reduced = cost.withoutPhyrexianSymbols(1).reducedBy(new ManaCost("{W}"));

        assertThat(reduced.getPhyrexianManaCount()).isEqualTo(1);
        assertThat(reduced.getGenericCost()).isEqualTo(1);
    }

    @Nested
    @DisplayName("withPhyrexianSymbolsSettled")
    class WithPhyrexianSymbolsSettled {

        @Test
        @DisplayName("Offers each choice of the symbols paid with life, the others costing their color")
        void offersEachChoice() {
            assertThat(new ManaCost("{1}{W/P}{U/P}").withPhyrexianSymbolsSettled(1)).hasSize(2)
                    .noneMatch(ManaCost::hasPhyrexianMana);
            ManaPool white = new ManaPool();
            white.add(ManaColor.WHITE, 2);
            assertThat(new ManaCost("{1}{W/P}{U/P}").withPhyrexianSymbolsSettled(1))
                    .filteredOn(cost -> cost.canPay(white, 0)).hasSize(1);
        }

        @Test
        @DisplayName("Symbols of one color are one choice, and a hybrid one still costs either color")
        void sameSymbolsAreOneChoice() {
            assertThat(new ManaCost("{B/P}{B/P}").withPhyrexianSymbolsSettled(1)).hasSize(1);
            ManaPool red = new ManaPool();
            red.add(ManaColor.RED, 1);
            assertThat(new ManaCost("{R/W/P}").withPhyrexianSymbolsSettled(0)).singleElement()
                    .matches(cost -> cost.canPay(red, 0)).matches(cost -> !cost.canPay(new ManaPool(), 0));
        }

        @Test
        @DisplayName("No more symbols than the cost has can be paid with life")
        void noMoreThanTheCostHas() {
            assertThat(new ManaCost("{2}{G/P}").withPhyrexianSymbolsSettled(2)).isEmpty();
        }
    }

    @Nested
    @DisplayName("withPhyrexianLifeAtMost")
    class WithPhyrexianLifeAtMost {

        @Test
        @DisplayName("Is the cost itself when the life covers every Phyrexian symbol")
        void enoughLife() {
            ManaCost cost = new ManaCost("{1}{B/P}{B/P}");
            assertThat(cost.withPhyrexianLifeAtMost(4)).containsExactly(cost);
        }

        @Test
        @DisplayName("Owes mana for each symbol the life doesn't cover")
        void owesManaForTheRest() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 1);
            ManaCost cost = new ManaCost("{1}{B/P}{B/P}");
            assertThat(cost.withPhyrexianLifeAtMost(3)).noneMatch(payable -> payable.canPay(pool, 0));
            pool.add(ManaColor.BLACK, 1);
            assertThat(cost.withPhyrexianLifeAtMost(3)).anyMatch(payable -> payable.canPay(pool, 0));
            assertThat(cost.withPhyrexianLifeAtMost(1)).noneMatch(payable -> payable.canPay(pool, 0));
            assertThat(cost.withPhyrexianLifeAtMost(-5)).noneMatch(payable -> payable.canPay(pool, 0));
        }
    }

    @Nested
    @DisplayName("payPhyrexianManaAuto")
    class PayPhyrexianManaAuto {

        @Test
        @DisplayName("pays with mana when the rest of the cost stays payable")
        void paysWithManaWhenRestStaysPayable() {
            // Birthing Pod ability: {1}{G/P} with {G}{G} in pool — pay {G/P} with one G, {1} with the other
            ManaCost cost = new ManaCost("{1}{G/P}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 2);

            int lifeCost = cost.payPhyrexianManaAuto(pool, ManaSpendContext.NONE, 0);

            assertThat(lifeCost).isZero();
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(cost.canPay(pool, 0)).isTrue();
        }

        @Test
        @DisplayName("pays with life when spending mana would starve the generic part")
        void paysWithLifeWhenManaWouldStarveGeneric() {
            // {1}{G/P} with a single G: greedily spending the G on {G/P} would leave the
            // {1} unpayable although canPay accepted the cost ({G/P} via 2 life)
            ManaCost cost = new ManaCost("{1}{G/P}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 1);
            assertThat(cost.canPay(pool, 0)).isTrue();

            int lifeCost = cost.payPhyrexianManaAuto(pool, ManaSpendContext.NONE, 0);

            assertThat(lifeCost).isEqualTo(2);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(cost.canPay(pool, 0)).isTrue();
        }

        @Test
        @DisplayName("pays with life when the pool has no matching mana")
        void paysWithLifeWhenNoMatchingMana() {
            ManaCost cost = new ManaCost("{G/P}");
            ManaPool pool = new ManaPool();

            assertThat(cost.payPhyrexianManaAuto(pool, ManaSpendContext.NONE, 0)).isEqualTo(2);
        }

        @Test
        @DisplayName("reserves colored requirements before spending mana on Phyrexian symbols")
        void reservesColoredCosts() {
            // Dismember-style {1}{B/P}{B/P} with {B}{B}: one B can cover one Phyrexian
            // symbol, but the other B must stay reserved for the generic {1}
            ManaCost cost = new ManaCost("{1}{B/P}{B/P}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLACK, 2);
            assertThat(cost.canPay(pool, 0)).isTrue();

            int lifeCost = cost.payPhyrexianManaAuto(pool, ManaSpendContext.NONE, 0);

            assertThat(lifeCost).isEqualTo(2);
            assertThat(pool.get(ManaColor.BLACK)).isEqualTo(1);
            assertThat(cost.canPay(pool, 0)).isTrue();
        }
    }

    @Nested
    @DisplayName("canPay for X costs")
    class CanPayForXCosts {

        @Test
        void singleXRequiresOneManaPerX() {
            ManaCost cost = new ManaCost("{X}{R}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 4); // 3 for X=3 plus 1 for the {R}
            assertThat(cost.canPay(pool, 3)).isTrue();
        }

        @Test
        void whiteSunsZenithPayingX3RequiresTenMana() {
            // {X}{X}{X}{W} at X=3 costs 9 generic + 1 white = 10 total.
            ManaCost cost = new ManaCost("{X}{X}{X}{W}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 10);
            assertThat(cost.canPay(pool, 3)).isTrue();
        }

        @Test
        void whiteSunsZenithPayingX3WithNineManaIsInsufficient() {
            // Regression: prior to the fix this returned true because only
            // xValue (not xValue * 3) was added to the generic requirement.
            ManaCost cost = new ManaCost("{X}{X}{X}{W}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 9);
            assertThat(cost.canPay(pool, 3)).isFalse();
        }

        @Test
        void doubleXPayingX2RequiresFourManaPlusColoredCost() {
            ManaCost cost = new ManaCost("{X}{X}{R}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 5); // 4 for X=2 plus 1 for the {R}
            assertThat(cost.canPay(pool, 2)).isTrue();

            ManaPool underfunded = new ManaPool();
            underfunded.add(ManaColor.RED, 4);
            assertThat(cost.canPay(underfunded, 2)).isFalse();
        }
    }

    @Nested
    @DisplayName("pay drains the correct amount")
    class PayDrainsCorrectAmount {

        @Test
        void whiteSunsZenithPayingX3DrainsTenMana() {
            ManaCost cost = new ManaCost("{X}{X}{X}{W}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 10);

            cost.pay(pool, ManaSpendContext.NONE, 3);

            assertThat(pool.getTotal()).isZero();
        }

        @Test
        void singleXPayingX3DrainsFourMana() {
            ManaCost cost = new ManaCost("{X}{R}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 10);

            cost.pay(pool, ManaSpendContext.NONE, 3);

            // 1 colored + 3 generic consumed, 6 remain.
            assertThat(pool.getTotal()).isEqualTo(6);
        }

        @Test
        void doubleXPayingX2DrainsFiveMana() {
            ManaCost cost = new ManaCost("{X}{X}{R}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 10);

            cost.pay(pool, ManaSpendContext.NONE, 2);

            // 1 colored + 4 generic consumed, 5 remain.
            assertThat(pool.getTotal()).isEqualTo(5);
        }
    }

    @Nested
    @DisplayName("calculateMaxX respects X-symbol count")
    class CalculateMaxXRespectsXSymbolCount {

        @Test
        void costWithoutXReturnsZero() {
            ManaCost cost = new ManaCost("{2}{W}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 10);
            assertThat(cost.calculateMaxX(pool, ManaSpendContext.NONE, 0)).isZero();
        }

        @Test
        void singleXMaxXIsRemainingMana() {
            ManaCost cost = new ManaCost("{X}{R}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 6);
            // 1 mana goes to {R}, 5 remain for X.
            assertThat(cost.calculateMaxX(pool, ManaSpendContext.NONE, 0)).isEqualTo(5);
        }

        @Test
        void whiteSunsZenithWithTenWhiteMaxXIsThree() {
            // Prior to the fix this returned 9 (because X was counted once).
            ManaCost cost = new ManaCost("{X}{X}{X}{W}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 10);
            assertThat(cost.calculateMaxX(pool, ManaSpendContext.NONE, 0)).isEqualTo(3);
        }

        @Test
        void doubleXWithFiveRedMaxXIsTwo() {
            // {X}{X}{R} with 5 red: 1 for {R}, 4 remain / 2 = maxX=2.
            ManaCost cost = new ManaCost("{X}{X}{R}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 5);
            assertThat(cost.calculateMaxX(pool, ManaSpendContext.NONE, 0)).isEqualTo(2);
        }

        @Test
        void hybridSymbolsReduceMaxX() {
            ManaCost cost = new ManaCost("{X}{G/U}{G/U}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLUE, 2);
            pool.add(ManaColor.GREEN, 1);

            assertThat(cost.calculateMaxX(pool, ManaSpendContext.NONE, 0)).isEqualTo(1);
        }

        @Test
        void tripleXWithSevenColorlessMaxXIsTwo() {
            // {X}{X}{X}{1} with 7 colorless: 1 generic + 6 for X, 6/3 = 2.
            ManaCost cost = new ManaCost("{X}{X}{X}{1}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS, 7);
            assertThat(cost.calculateMaxX(pool, ManaSpendContext.NONE, 0)).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("flashback multi-X")
    class FlashbackMultiX {

        @Test
        @DisplayName("Flashback mana a payment accepts pays X once per {X} symbol")
        void flashbackDoubleXPayingX2DrainsFiveFromFlashbackMana() {
            ManaCost cost = new ManaCost("{X}{X}{R}");
            ManaPool pool = new ManaPool();
            new ManaRestriction.FlashbackSpellsFromGraveyard().applyTo(pool, ManaColor.RED, 6);
            ManaSpendContext flashback = ManaSpendContext.NONE
                    .acceptingRestrictions(Set.of(new ManaRestriction.FlashbackSpellsFromGraveyard()));

            assertThat(cost.canPay(pool, flashback, 2)).isTrue();
            cost.pay(pool, flashback, 2);
            assertThat(pool.getRestrictedManaTotal(ManaRestriction.FlashbackSpellsFromGraveyard.class::isInstance)).isEqualTo(1);
        }

        @Test
        @DisplayName("Four flashback mana can't pay {X}{X}{R} with X 2")
        void flashbackDoubleXPayingX2WithFourTotalIsInsufficient() {
            ManaCost cost = new ManaCost("{X}{X}{R}");
            ManaPool pool = new ManaPool();
            new ManaRestriction.FlashbackSpellsFromGraveyard().applyTo(pool, ManaColor.RED, 4);
            ManaSpendContext flashback = ManaSpendContext.NONE
                    .acceptingRestrictions(Set.of(new ManaRestriction.FlashbackSpellsFromGraveyard()));

            assertThat(cost.canPay(pool, flashback, 2)).isFalse();
        }
    }

    @Nested
    @DisplayName("xColorRestriction multi-X")
    class XColorRestrictionMultiX {

        @Test
        void xColorRestrictedDoubleXPayingX2DrainsFourOfRestrictedColor() {
            ManaCost cost = new ManaCost("{X}{X}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLACK, 4);

            assertThat(cost.canPay(pool, ManaSpendContext.NONE, 2, EnumSet.of(ManaColor.BLACK), 0)).isTrue();
            cost.pay(pool, ManaSpendContext.NONE, 2, EnumSet.of(ManaColor.BLACK), 0, false);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        void xColorRestrictedDoubleXPayingX2WithThreeBlackIsInsufficient() {
            ManaCost cost = new ManaCost("{X}{X}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLACK, 3);
            assertThat(cost.canPay(pool, ManaSpendContext.NONE, 2, EnumSet.of(ManaColor.BLACK), 0)).isFalse();
        }

        @Test
        void xColorRestrictedDoubleXCalculateMaxXHalvesAvailableMana() {
            // Prior to the fix this returned the full restricted total.
            ManaCost cost = new ManaCost("{X}{X}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLACK, 6);
            assertThat(cost.calculateMaxX(pool, ManaSpendContext.NONE, EnumSet.of(ManaColor.BLACK), 0)).isEqualTo(3);
        }
    }

    @Nested
    @DisplayName("hybrid mana")
    class HybridMana {

        @Test
        @DisplayName("convoke does not treat hybrid symbols as free")
        void convokePaysHybridSymbolsBeforeGenericMana() {
            ManaCost cost = new ManaCost("{3}{W/U}{W/U}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 2);
            pool.add(ManaColor.BLUE, 2);

            assertThat(cost.canPayWithConvoke(pool, 0, List.of())).isFalse();
            assertThat(cost.canPayWithConvoke(pool, 0, List.of(ManaColor.GREEN))).isTrue();
            assertThat(cost.canPayWithConvoke(pool, 0, List.of(ManaColor.GREEN, ManaColor.GREEN))).isTrue();

            cost.payWithConvoke(pool, ManaSpendContext.NONE, 0, List.of(ManaColor.GREEN));

            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("Creatures or artifacts beyond what the cost has mana for don't make it unpayable, but can't all be tapped for it")
        void leavesOutConvokeTheCostHasNoManaFor() {
            ManaCost cost = new ManaCost("{1}{B}{B}");
            VirtualManaPool pool = new VirtualManaPool();
            pool.add(ManaColor.BLACK, 1);
            pool.addOneOf(List.of(Map.of(ManaUnit.plain(ManaColor.BLACK), 1), Map.of(ManaUnit.plain(ManaColor.RED), 1)));
            List<ManaColor> artifacts = Arrays.asList(null, null, null);

            assertThat(cost.canPay(pool, ManaSpendContext.NONE, 0, 0)).isFalse();
            assertThat(cost.canPayWithConvokeOfAny(pool, ManaSpendContext.NONE, 0, artifacts)).isTrue();
            assertThat(cost.canPayWithConvokeOfAny(pool, ManaSpendContext.NONE, 0,
                    List.of(ManaColor.GREEN, ManaColor.GREEN))).isTrue();
            assertThat(cost.canPayWithConvoke(pool, ManaSpendContext.NONE, 0, artifacts)).isFalse();
            assertThat(new ManaCost("{1}{B}{B}{B}").canPayWithConvokeOfAny(pool, ManaSpendContext.NONE, 0, artifacts))
                    .isFalse();
        }

        @Test
        void convokePaysMonocoloredHybridGenericAlternativeOneManaAtATime() {
            ManaCost cost = new ManaCost("{2/W}");

            assertThat(cost.canPayWithConvoke(new ManaPool(), 0, List.of(ManaColor.GREEN))).isFalse();
            assertThat(cost.canPayWithConvoke(new ManaPool(), 0,
                    List.of(ManaColor.GREEN, ManaColor.GREEN))).isTrue();
        }

        @Test
        void hybridPhyrexianManaUsesEitherColorOrLife() {
            ManaCost cost = new ManaCost("{1}{R/G/P}");
            assertThat(cost.hasPhyrexianMana()).isTrue();
            assertThat(cost.getPhyrexianManaCount()).isEqualTo(1);
            assertThat(cost.getManaValue()).isEqualTo(2);

            ManaPool red = new ManaPool();
            red.add(ManaColor.RED, 2);
            assertThat(cost.canPay(red, 0)).isTrue();
            assertThat(cost.payPhyrexianManaAuto(red, ManaSpendContext.NONE, 0)).isZero();
            assertThat(red.get(ManaColor.RED)).isEqualTo(1);

            ManaPool noColor = new ManaPool();
            noColor.add(ManaColor.COLORLESS, 1);
            assertThat(cost.canPay(noColor, 0)).isTrue();
            assertThat(cost.payPhyrexianManaAuto(noColor, ManaSpendContext.NONE, 0)).isEqualTo(2);
            assertThat(noColor.get(ManaColor.COLORLESS)).isEqualTo(1);
        }

        @Test
        void colorHybridManaValueCountsAsOne() {
            // {1}{W/B} — generic 1 + one color-hybrid symbol = mana value 2.
            assertThat(new ManaCost("{1}{W/B}").getManaValue()).isEqualTo(2);
        }

        @Test
        void monocoloredHybridManaValueUsesGenericSide() {
            // CR 202.3f: the mana value of {2/W} is 2.
            assertThat(new ManaCost("{2/W}").getManaValue()).isEqualTo(2);
        }

        @Test
        void colorHybridPaidWithEitherColor() {
            ManaCost cost = new ManaCost("{1}{W/B}");

            ManaPool white = new ManaPool();
            white.add(ManaColor.WHITE, 2);
            assertThat(cost.canPay(white, 0)).isTrue();

            ManaPool black = new ManaPool();
            black.add(ManaColor.WHITE, 1);
            black.add(ManaColor.BLACK, 1);
            assertThat(cost.canPay(black, 0)).isTrue();
        }

        @Test
        void colorHybridCannotBePaidWithUnlistedColor() {
            // {W/B} must be paid with white or black — red can only cover the {1}.
            ManaCost cost = new ManaCost("{1}{W/B}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 2);
            assertThat(cost.canPay(pool, 0)).isFalse();
        }

        @Test
        void colorHybridDrainsExactlyTheCost() {
            ManaCost cost = new ManaCost("{1}{W/B}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1);
            pool.add(ManaColor.BLACK, 1);

            cost.pay(pool, ManaSpendContext.NONE, 0);

            // One mana for {W/B}, one for {1}: pool fully drained.
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        void monocoloredHybridPaidWithGenericWhenColorUnavailable() {
            // {2/W} with no white: pay the 2-generic alternative.
            ManaCost cost = new ManaCost("{2/W}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS, 2);
            assertThat(cost.canPay(pool, 0)).isTrue();
            cost.pay(pool, ManaSpendContext.NONE, 0);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        void monocoloredHybridPaidWithSingleColoredMana() {
            // {2/W} with one white: pay the cheaper colored side.
            ManaCost cost = new ManaCost("{2/W}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1);
            assertThat(cost.canPay(pool, 0)).isTrue();
            cost.pay(pool, ManaSpendContext.NONE, 0);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("Hybrid pip cannot reuse mana already needed for a fixed colored pip")
        void hybridPipCannotReuseManaClaimedByColoredPip() {
            // {U}{U/R}{R} with exactly U + R + G: the U and R are consumed by the fixed pips,
            // leaving only G, which cannot pay the {U/R} hybrid. Must be unpayable.
            ManaCost cost = new ManaCost("{U}{U/R}{R}");

            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLUE, 1);
            pool.add(ManaColor.RED, 1);
            pool.add(ManaColor.GREEN, 1);

            assertThat(cost.canPay(pool, 0)).isFalse();
        }

        @Test
        @DisplayName("Paying a cost with a fixed and a hybrid pip spends exactly the right mana")
        void payingHybridCostSpendsTheRightMana() {
            ManaCost cost = new ManaCost("{U}{U/R}{R}");

            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLUE, 2);
            pool.add(ManaColor.RED, 1);

            assertThat(cost.canPay(pool, 0)).isTrue();
            cost.pay(pool, ManaSpendContext.NONE, 0);

            // {U} from a blue, {U/R} from the other blue, {R} from the red — pool fully drained.
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("Two hybrid pips competing for a single color are both satisfied")
        void competingHybridPipsAreBothSatisfied() {
            // {U/G}{U/R} with U + G: a naive assignment of U to the first pip would strand the
            // second; a correct assignment gives G to the first pip and U to the second.
            ManaCost cost = new ManaCost("{U/G}{U/R}");

            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLUE, 1);
            pool.add(ManaColor.GREEN, 1);

            assertThat(cost.canPay(pool, 0)).isTrue();
            cost.pay(pool, ManaSpendContext.NONE, 0);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("Two identical hybrid pips each spend their own mana")
        void repeatedHybridPipsEachSpendMana() {
            // {R/G}{R/G} (Burning-Tree Emissary): the two pips are identical, so a set-like
            // collapse would charge for only one of them.
            ManaCost cost = new ManaCost("{R/G}{R/G}");

            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 1);
            pool.add(ManaColor.GREEN, 1);

            assertThat(cost.canPay(pool, 0)).isTrue();
            cost.pay(pool, ManaSpendContext.NONE, 0);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("Context-aware pay spends mana for hybrid pips instead of leaving them free")
        void contextAwarePaySpendsHybridPips() {
            // The context overloads (used when casting a spell) must charge for hybrid symbols;
            // otherwise a purely hybrid cost like Burning-Tree Emissary's {R/G}{R/G} costs nothing.
            ManaCost cost = new ManaCost("{R/G}{R/G}");

            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 1);
            pool.add(ManaColor.GREEN, 1);
            cost.pay(pool, ManaSpendContext.NONE, 0);
            assertThat(pool.getTotal()).isZero();

            // A spell's payment is judged the same way.
            ManaPool restrictedCtxPool = new ManaPool();
            restrictedCtxPool.add(ManaColor.RED, 1);
            restrictedCtxPool.add(ManaColor.GREEN, 1);
            cost.pay(restrictedCtxPool, ManaSpendContext.of(ManaSpendContext.Purpose.SPELL), 0);
            assertThat(restrictedCtxPool.getTotal()).isZero();
        }

        @Test
        @DisplayName("Context-aware pay still charges generic alongside a hybrid pip")
        void contextAwarePayChargesGenericAndHybrid() {
            ManaCost cost = new ManaCost("{1}{W/B}");

            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1);
            pool.add(ManaColor.BLACK, 1);

            cost.pay(pool, ManaSpendContext.NONE, 0);

            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("Subtype-or-planeswalker restricted mana pays only matching spell costs")
        void subtypeOrPlaneswalkerRestrictedManaPaysMatchingSpell() {
            ManaRestriction.SubtypeOrPlaneswalkerSpells restriction =
                    new ManaRestriction.SubtypeOrPlaneswalkerSpells(CardSubtype.ELEMENTAL, CardSubtype.CHANDRA);
            ManaPool pool = new ManaPool();
            restriction.applyTo(pool, ManaColor.RED, 1);
            ManaCost cost = new ManaCost("{R}");

            assertThat(cost.canPay(pool, ManaSpendContext.NONE.acceptingRestrictions(Set.of(restriction)), 0)).isTrue();
            cost.pay(pool, ManaSpendContext.NONE.acceptingRestrictions(Set.of(restriction)), 0);
            assertThat(pool.getTotalAllMana()).isZero();
            assertThat(cost.canPay(pool, 0)).isFalse();
        }

        @Test
        @DisplayName("Subtype-or-planeswalker restricted mana pays hybrid spell costs")
        void subtypeOrPlaneswalkerRestrictedManaPaysHybridSpell() {
            ManaRestriction.SubtypeOrPlaneswalkerSpells restriction =
                    new ManaRestriction.SubtypeOrPlaneswalkerSpells(CardSubtype.ELEMENTAL, CardSubtype.CHANDRA);
            ManaPool pool = new ManaPool();
            restriction.applyTo(pool, ManaColor.RED, 1);
            ManaCost cost = new ManaCost("{R/G}");

            assertThat(cost.canPay(pool, ManaSpendContext.NONE.acceptingRestrictions(Set.of(restriction)), 0)).isTrue();
            cost.pay(pool, ManaSpendContext.NONE.acceptingRestrictions(Set.of(restriction)), 0);
            assertThat(pool.getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Context-aware canPay enforces a color hybrid pip (e.g. an activated ability cost)")
        void contextAwareCanPayEnforcesHybrid() {
            // The context overload (used by ability activation) must not treat {U/B} as free.
            ManaCost cost = new ManaCost("{U/B}");

            ManaPool empty = new ManaPool();
            assertThat(cost.canPay(empty, ManaSpendContext.NONE, 0)).isFalse();

            ManaPool blue = new ManaPool();
            blue.add(ManaColor.BLUE, 1);
            assertThat(cost.canPay(blue, ManaSpendContext.NONE, 0)).isTrue();

            ManaPool black = new ManaPool();
            black.add(ManaColor.BLACK, 1);
            assertThat(cost.canPay(black, ManaSpendContext.NONE, 0)).isTrue();

            ManaPool offColor = new ManaPool();
            offColor.add(ManaColor.RED, 1);
            assertThat(cost.canPay(offColor, ManaSpendContext.NONE, 0)).isFalse();
        }

        @Test
        @DisplayName("Context-aware canPay makes a hybrid pip compete with generic for the same mana")
        void contextAwareHybridReservesGeneric() {
            // {1}{U/B}: one blue can only cover one of the two pips, so a single blue is not enough.
            ManaCost cost = new ManaCost("{1}{U/B}");

            ManaPool one = new ManaPool();
            one.add(ManaColor.BLUE, 1);
            assertThat(cost.canPay(one, ManaSpendContext.NONE, 0)).isFalse();

            ManaPool two = new ManaPool();
            two.add(ManaColor.BLUE, 1);
            two.add(ManaColor.COLORLESS, 1);
            assertThat(cost.canPay(two, ManaSpendContext.NONE, 0)).isTrue();
        }
    }

    @Nested
    @DisplayName("canPayWithSpending")
    class CanPayWithSpending {

        @Test
        @DisplayName("Mana of any type pays a {C} symbol with colored mana")
        void anyTypePaysColorlessSymbol() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 3);

            assertThat(new ManaCost("{2}{C}").canPayWithSpending(pool, ManaSpendContext.NONE, 0, AnyManaSpending.ANY_TYPE)).isTrue();
        }

        @Test
        @DisplayName("Mana of any type pays an {S} symbol only when a snow source made it")
        void anyTypeLeavesSnowSymbolToSnowMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 3);
            ManaCost cost = new ManaCost("{1}{U}{S}");

            assertThat(cost.canPayWithSpending(pool, ManaSpendContext.NONE, 0, AnyManaSpending.ANY_TYPE)).isFalse();
            assertThatThrownBy(() -> cost.payAsGeneric(pool, ManaSpendContext.NONE, 0, 0))
                    .isInstanceOf(IllegalStateException.class);
            pool.add(ManaColor.GREEN, 2, ManaProvenance.of(ManaSourceTrait.SNOW));
            assertThat(cost.canPayWithSpending(pool, ManaSpendContext.NONE, 0, AnyManaSpending.ANY_TYPE)).isTrue();
            assertThat(cost.canPayAsGeneric(pool, 0, 3)).isFalse();

            cost.payAsGeneric(pool, ManaSpendContext.NONE, 0, 0);

            assertThat(pool.getTotal()).isEqualTo(2);
            assertThat(pool.getSourceMana(ManaSourceTrait.SNOW, ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("Mana of any type pays a legendary-source symbol only when a legendary source made it")
        void anyTypeLeavesLegendarySymbolToLegendaryMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 2);
            ManaCost cost = new ManaCost("{U}{L}");

            assertThat(cost.canPayAsGeneric(pool, 0, 0)).isFalse();
            pool.add(ManaColor.GREEN, 1, ManaProvenance.of(ManaSourceTrait.LEGENDARY));
            assertThat(cost.canPayAsGeneric(pool, 0, 0)).isTrue();

            cost.payAsGeneric(pool, ManaSpendContext.NONE, 0, 0);

            assertThat(pool.getTotal()).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.LEGENDARY, ManaColor.GREEN)).isZero();
        }

        @Test
        @DisplayName("Mana spent as though any color leaves a {C} symbol to colorless mana")
        void asThoughAnyColorLeavesColorlessSymbol() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 3);
            ManaCost cost = new ManaCost("{2}{C}");

            assertThat(cost.canPayWithSpending(pool, ManaSpendContext.NONE, 0, AnyManaSpending.AS_THOUGH_ANY_COLOR)).isFalse();
            pool.add(ManaColor.COLORLESS, 1);
            assertThat(cost.canPayWithSpending(pool, ManaSpendContext.NONE, 0, AnyManaSpending.AS_THOUGH_ANY_COLOR)).isTrue();
        }

        @Test
        @DisplayName("Mana spent as though any color pays colored symbols, and a tax is added")
        void asThoughAnyColorPaysColoredSymbolsWithTax() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 2);
            ManaCost cost = new ManaCost("{U}{U}");

            assertThat(cost.canPayWithSpending(pool, ManaSpendContext.NONE, 0, AnyManaSpending.NONE)).isFalse();
            assertThat(cost.canPayWithSpending(pool, ManaSpendContext.NONE, 0, AnyManaSpending.AS_THOUGH_ANY_COLOR)).isTrue();
            assertThat(cost.canPayWithSpending(pool, ManaSpendContext.NONE, 1, AnyManaSpending.AS_THOUGH_ANY_COLOR)).isFalse();
        }
    }

    @Nested
    @DisplayName("Exact payment")
    class ExactPayment {

        @Test
        @DisplayName("A hybrid symbol takes the color the other symbols don't need")
        void hybridTakesTheColorTheOtherSymbolsDoNotNeed() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1);
            pool.add(ManaColor.BLUE, 1);
            ManaCost cost = new ManaCost("{W/U}{W}");

            assertThat(cost.canPay(pool)).isTrue();
            cost.pay(pool, ManaSpendContext.NONE, 0);

            assertThat(pool.getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Two hybrid symbols sharing a color are paid from the colors each needs")
        void overlappingHybridsArePaidWithoutStarvingEachOther() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1);
            pool.add(ManaColor.BLUE, 1);
            ManaCost cost = new ManaCost("{W/U}{W/B}");

            assertThat(cost.canPay(pool)).isTrue();
            cost.pay(pool, ManaSpendContext.NONE, 0);

            assertThat(pool.getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("{S} is paid with snow mana of a color the colored symbols don't need")
        void snowSymbolLeavesTheSnowManaAColoredSymbolNeeds() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1, ManaProvenance.of(ManaSourceTrait.SNOW));
            pool.add(ManaColor.GREEN, 1, ManaProvenance.of(ManaSourceTrait.SNOW));
            ManaCost cost = new ManaCost("{S}{W}");

            assertThat(cost.canPay(pool)).isTrue();
            cost.pay(pool, ManaSpendContext.NONE, 0);

            assertThat(pool.getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A {2/W} symbol is paid with white when white is spare, else with two mana")
        void monoHybridPaysWithColorOrTwoGeneric() {
            ManaPool withWhite = new ManaPool();
            withWhite.add(ManaColor.WHITE, 1);
            withWhite.add(ManaColor.RED, 1);
            ManaCost cost = new ManaCost("{2/W}");

            cost.pay(withWhite, ManaSpendContext.NONE, 0);
            assertThat(withWhite.get(ManaColor.WHITE)).isZero();
            assertThat(withWhite.get(ManaColor.RED)).isEqualTo(1);

            ManaPool withoutWhite = new ManaPool();
            withoutWhite.add(ManaColor.RED, 2);
            assertThat(cost.canPay(withoutWhite)).isTrue();
            cost.pay(withoutWhite, ManaSpendContext.NONE, 0);
            assertThat(withoutWhite.getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A {2/W} symbol is paid with two mana when the only white is needed for a {W}")
        void monoHybridLeavesTheWhiteAColoredSymbolNeeds() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1);
            pool.add(ManaColor.RED, 2);
            ManaCost cost = new ManaCost("{2/W}{W}");

            assertThat(cost.canPay(pool)).isTrue();
            cost.pay(pool, ManaSpendContext.NONE, 0);

            assertThat(pool.getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("{C} must be paid with colorless mana")
        void colorlessSymbolNeedsColorlessMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 3);
            ManaCost cost = new ManaCost("{C}{1}");

            assertThat(cost.canPay(pool)).isFalse();
            pool.add(ManaColor.COLORLESS, 1);
            assertThat(cost.canPay(pool)).isTrue();
            cost.pay(pool, ManaSpendContext.NONE, 0);

            assertThat(pool.get(ManaColor.COLORLESS)).isZero();
            assertThat(pool.get(ManaColor.RED)).isEqualTo(2);
        }

        @Test
        @DisplayName("Generic mana is paid with colorless mana before colored mana")
        void genericPrefersColorless() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS, 1);
            pool.add(ManaColor.GREEN, 1);

            new ManaCost("{1}").pay(pool, ManaSpendContext.NONE, 0);

            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("Checking a cost leaves the pool untouched")
        void canPayDoesNotChangeThePool() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1);
            pool.add(ManaColor.BLUE, 2, ManaProvenance.of(ManaSourceTrait.SNOW));
            new ManaRestriction.ArtifactSpells().applyTo(pool, ManaColor.COLORLESS, 1);

            new ManaCost("{S}{W/U}{2}").canPay(pool);

            assertThat(pool.get(ManaColor.WHITE)).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.SNOW, ManaColor.BLUE)).isEqualTo(2);
            assertThat(pool.getRestrictedMana(ManaRestriction.ArtifactSpells.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Spending context")
    class SpendingContext {

        @Test
        @DisplayName("Mana restricted to artifacts is spent before unrestricted mana on an artifact")
        void restrictedManaIsSpentFirst() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS, 1);
            new ManaRestriction.ArtifactSpells().applyTo(pool, ManaColor.COLORLESS, 1);
            ManaSpendContext artifact = ManaSpendContext.of(ManaSpendContext.Purpose.SPELL)
                    .acceptingRestrictions(Set.of(new ManaRestriction.ArtifactSpells()));

            new ManaCost("{1}").pay(pool, artifact, 0, 0);

            assertThat(pool.getRestrictedMana(ManaRestriction.ArtifactSpells.class::isInstance, ManaColor.COLORLESS)).isZero();
            assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(1);
        }

        @Test
        @DisplayName("Mana restricted to artifacts can't pay for a payment that doesn't accept it")
        void restrictedManaNeedsItsContext() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.ArtifactSpells().applyTo(pool, ManaColor.COLORLESS, 2);
            ManaCost cost = new ManaCost("{2}");

            assertThat(cost.canPay(pool, ManaSpendContext.NONE, 0, 0)).isFalse();
            assertThat(cost.canPay(pool, ManaSpendContext.NONE.acceptingRestrictions(
                    Set.of(new ManaRestriction.ArtifactSpells())), 0, 0)).isTrue();
        }

        @Test
        @DisplayName("Powerstone mana can pay a {C} symbol of an artifact spell")
        void powerstoneManaPaysColorlessSymbol() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Powerstone().applyTo(pool, ManaColor.COLORLESS, 1);
            ManaSpendContext artifact = ManaSpendContext.of(ManaSpendContext.Purpose.SPELL)
                    .acceptingRestrictions(Set.of(new ManaRestriction.NonartifactSpellsProhibited()));
            ManaCost cost = new ManaCost("{C}");

            assertThat(cost.canPay(pool, artifact, 0, 0)).isTrue();
            cost.pay(pool, artifact, 0, 0);

            assertThat(pool.getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Mana for colorless spells or colorless permanents' abilities pays a cost with {C}")
        void colorlessSpellOrAbilityManaPaysCostWithColorlessSymbol() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.ColorlessSpellsOrPermanentAbilities().applyTo(pool, ManaColor.COLORLESS, 1);
            pool.add(ManaColor.RED, 1);
            ManaCost cost = new ManaCost("{C}{R}");

            assertThat(cost.canPay(pool)).isTrue();
            cost.pay(pool, ManaSpendContext.NONE, 0);

            assertThat(pool.getTotalAllMana()).isZero();
            assertThat(new ManaCost("{1}").canPay(withColorlessSpellOrAbilityMana(), ManaSpendContext.NONE, 0, 0))
                    .isFalse();
        }

        private ManaPool withColorlessSpellOrAbilityMana() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.ColorlessSpellsOrPermanentAbilities().applyTo(pool, ManaColor.COLORLESS, 1);
            return pool;
        }

        @Test
        @DisplayName("Mana that may be spent as though it were any color pays restricted-bucket mana's color too")
        void spendingPermissionAppliesToRestrictedMana() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.ArtifactSpells().applyTo(pool, ManaColor.COLORLESS, 1);
            ManaSpendContext artifact = ANY_COLOR.acceptingRestrictions(
                    Set.of(new ManaRestriction.ArtifactSpells()));

            assertThat(new ManaCost("{U}").canPay(pool, artifact, 0, 0)).isTrue();
        }
    }

    @Nested
    @DisplayName("Restricted mana units")
    class RestrictedManaUnits {

        private static final ManaRestriction LEGENDARY = new ManaRestriction.LegendarySpells();

        @Test
        @DisplayName("Mana for legendary spells pays only a payment that accepts its restriction")
        void legendaryManaNeedsAcceptance() {
            ManaPool pool = new ManaPool();
            LEGENDARY.applyTo(pool, ManaColor.WHITE, 2);
            ManaCost cost = new ManaCost("{1}{W}");

            assertThat(cost.canPay(pool, ManaSpendContext.NONE, 0, 0)).isFalse();
            assertThat(cost.canPay(pool, ManaSpendContext.NONE.acceptingRestrictions(Set.of(LEGENDARY)), 0, 0))
                    .isTrue();
        }

        @Test
        @DisplayName("Restricted mana is spent before unrestricted mana when the payment accepts it")
        void restrictedUnitsAreSpentFirst() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1);
            LEGENDARY.applyTo(pool, ManaColor.WHITE, 1);

            ManaPayment payment = new ManaCost("{W}").pay(pool,
                    ManaSpendContext.NONE.acceptingRestrictions(Set.of(LEGENDARY)), 0, 0);

            assertThat(pool.getRestrictedMana(ManaRestriction.LegendarySpells.class::isInstance, ManaColor.WHITE)).isZero();
            assertThat(pool.get(ManaColor.WHITE)).isEqualTo(1);
            assertThat(payment.units()).containsOnlyKeys(new ManaUnit(ManaColor.WHITE, LEGENDARY, Set.of(),
                    ManaProvenance.NONE, ManaExpiry.STEP));
        }

        @Test
        @DisplayName("Mana for creature spells of one type is spent before mana for legendary spells")
        void narrowerRestrictionIsSpentFirst() {
            ManaPool pool = new ManaPool();
            LEGENDARY.applyTo(pool, ManaColor.GREEN, 1);
            new ManaRestriction.SubtypeCreatureSpells(CardSubtype.ELF).applyTo(pool, ManaColor.GREEN, 1);
            ManaSpendContext context = ManaSpendContext.NONE.acceptingRestrictions(
                    Set.of(LEGENDARY, new ManaRestriction.SubtypeCreatureSpells(CardSubtype.ELF)));

            new ManaCost("{G}").pay(pool, context, 0, 0);

            assertThat(pool.getRestrictedMana(new ManaRestriction.SubtypeCreatureSpells(CardSubtype.ELF)::equals, ManaColor.GREEN)).isZero();
            assertThat(pool.getRestrictedMana(ManaRestriction.LegendarySpells.class::isInstance, ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("Restricted mana is left out of the pool's unrestricted totals but counts among all its mana")
        void restrictedUnitsStayOutOfUnrestrictedTotals() {
            ManaPool pool = new ManaPool();
            LEGENDARY.applyTo(pool, ManaColor.COLORLESS, 2);

            assertThat(pool.get(ManaColor.COLORLESS)).isZero();
            assertThat(pool.getTotal()).isZero();
            assertThat(pool.getTotalAllMana()).isEqualTo(2);
            assertThat(pool.getRestrictedMana(ManaRestriction.LegendarySpells.class::isInstance, ManaColor.COLORLESS)).isEqualTo(2);
            assertThat(pool.toMap()).containsEntry("C", 2);
        }

        @Test
        @DisplayName("A payment that accepts legendary-spell mana spends it, and one that doesn't can't")
        void acceptedLegendaryRestrictionPaysTheCost() {
            ManaPool pool = new ManaPool();
            LEGENDARY.applyTo(pool, ManaColor.COLORLESS, 1);
            ManaCost cost = new ManaCost("{1}");

            assertThat(cost.canPay(pool, ManaSpendContext.NONE.acceptingRestrictions(Set.of(LEGENDARY)), 0)).isTrue();
            assertThat(cost.canPay(pool, ManaSpendContext.NONE, 0)).isFalse();
        }
    }

    @Nested
    @DisplayName("Mana riders")
    class ManaRiders {

        private static final ManaRider HASTE = new ManaRider.Haste(null, true);
        private static final ManaRider RIOT = new ManaRider.Riot();

        @Test
        @DisplayName("Mana whose rider fires for the payment is spent before mana without riders")
        void firingRiderIsSpentFirst() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 1);
            pool.add(ManaUnit.plain(ManaColor.RED).withRider(HASTE), 1);
            pool.add(ManaColor.RED, 1);

            ManaPayment payment = new ManaCost("{1}").pay(pool, ManaSpendContext.NONE.withFiringRiders(Set.of(HASTE)),
                    0, 0);

            assertThat(ManaPools.riderManaTotal(pool, HASTE)).isZero();
            assertThat(payment.units().keySet()).allMatch(unit -> unit.riders().contains(HASTE));
        }

        @Test
        @DisplayName("Mana whose riders can't fire for the payment is spent after every other mana")
        void riderThatCantFireIsSpentLast() {
            ManaPool pool = new ManaPool();
            pool.add(ManaUnit.plain(ManaColor.RED).withRider(RIOT), 1);
            pool.add(ManaColor.GREEN, 1);

            new ManaCost("{1}").pay(pool, ManaSpendContext.NONE.withFiringRiders(Set.of(HASTE)), 0, 0);

            assertThat(ManaPools.riderMana(pool, RIOT, ManaColor.RED)).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN)).isZero();
        }

        @Test
        @DisplayName("Mana whose riders can't fire still pays when nothing else can")
        void riderThatCantFireStillPays() {
            ManaPool pool = new ManaPool();
            pool.add(ManaUnit.plain(ManaColor.RED).withRider(RIOT), 1);

            new ManaCost("{R}").pay(pool, ManaSpendContext.NONE, 0, 0);

            assertThat(pool.getTotalAllMana()).isZero();
        }
    }

    @Nested
    @DisplayName("Spending mana as though it were another color")
    class SpendingAsThoughAnotherColor {

        @Test
        @DisplayName("All mana spendable as any color pays every colored symbol")
        void allManaAsAnyColor() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS, 2);
            ManaCost cost = new ManaCost("{U}{B}");

            assertThat(cost.canPay(pool, ANY_COLOR, 0, 0)).isTrue();
            cost.pay(pool, ANY_COLOR, 0, 0);

            assertThat(pool.getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Under Celestial Dawn white pays any color and other colors pay only generic")
        void celestialDawn() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLUE, 1);
            ManaSpendContext celestialDawn = ManaSpendContext.NONE.withPermissions(new ManaSpendPermissions(
                    false, true, false, AnyManaSpending.NONE, false, false));

            assertThat(new ManaCost("{U}").canPay(pool, celestialDawn, 0, 0)).isFalse();
            assertThat(new ManaCost("{1}").canPay(pool, celestialDawn, 0, 0)).isTrue();

            pool.add(ManaColor.WHITE, 1);
            assertThat(new ManaCost("{U}{1}").canPay(pool, celestialDawn, 0, 0)).isTrue();
        }

        @Test
        @DisplayName("Mana spent under a permission stays its own color")
        void spentManaKeepsItsColor() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS, 1);

            ManaPayment payment = new ManaCost("{B}").pay(pool, ANY_COLOR, 0, 0);

            assertThat(payment.units()).containsOnlyKeys(ManaUnit.plain(ManaColor.COLORLESS));
            assertThat(pool.get(ManaColor.BLACK)).isZero();
        }

        @Test
        @DisplayName("Mana spent on X as though it were a restricted color is counted as its own color")
        void xPaidUnderPermissionIsReportedByActualColor() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS, 1);
            pool.add(ManaColor.RED, 1);
            ManaCost cost = new ManaCost("{X}{R}");

            assertThat(cost.canPay(pool, ANY_COLOR, 1, Set.of(ManaColor.BLACK, ManaColor.RED), 0)).isTrue();
            Map<ManaColor, Integer> spentOnX = cost.pay(pool, ANY_COLOR, 1, Set.of(ManaColor.BLACK, ManaColor.RED),
                    0, false);

            assertThat(pool.getTotalAllMana()).isZero();
            assertThat(spentOnX.values().stream().mapToInt(Integer::intValue).sum()).isEqualTo(1);
            assertThat(spentOnX.getOrDefault(ManaColor.BLACK, 0)).isZero();
        }

        @Test
        @DisplayName("Snow mana spendable as any color pays colored symbols but other mana doesn't")
        void snowAsAnyColor() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 1, ManaProvenance.of(ManaSourceTrait.SNOW));
            pool.add(ManaColor.RED, 1);
            ManaSpendContext snowAsAnyColor = ManaSpendContext.NONE
                    .withPermissions(ManaSpendPermissions.snowManaAsAnyColor());

            assertThat(new ManaCost("{U}{R}").canPay(pool, snowAsAnyColor, 0, 0)).isTrue();
            assertThat(new ManaCost("{U}{B}").canPay(pool, snowAsAnyColor, 0, 0)).isFalse();
        }

        @Test
        @DisplayName("Blue mana spendable as any color pays every colored symbol but not {C}")
        void blueAsAnyColor() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLUE, 2);
            ManaSpendContext blueAsAnyColor = ManaSpendContext.NONE
                    .withPermissions(new ManaSpendPermissions(false, false, false, AnyManaSpending.NONE, false, true));

            assertThat(new ManaCost("{R}{G}").canPay(pool, blueAsAnyColor, 0, 0)).isTrue();
            assertThat(new ManaCost("{C}").canPay(pool, blueAsAnyColor, 0, 0)).isFalse();
            assertThat(new ManaCost("{R}").canPay(pool, ManaSpendContext.NONE, 0, 0)).isFalse();
        }

        @Test
        @DisplayName("White mana spendable as any color pays every colored symbol while other mana keeps its color")
        void whiteAsAnyColorKeepsOtherColors() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1);
            pool.add(ManaColor.GREEN, 1);
            ManaSpendContext falseDawn = ManaSpendContext.NONE.withPermissions(new ManaSpendPermissions(
                    false, false, true, AnyManaSpending.NONE, false, false));

            assertThat(new ManaCost("{B}{G}").canPay(pool, falseDawn, 0, 0)).isTrue();
            assertThat(new ManaCost("{B}{R}").canPay(pool, falseDawn, 0, 0)).isFalse();
        }

        @Test
        @DisplayName("A payment's permission lets mana pay a cost it otherwise can't")
        void paymentPermissionApplies() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1);
            ManaCost cost = new ManaCost("{R}");

            assertThat(cost.canPay(pool)).isFalse();
            assertThat(cost.canPay(pool, WHITE_AS_RED, 0)).isTrue();
            cost.pay(pool, WHITE_AS_RED, 0);

            assertThat(pool.getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A payment's permissions combine")
        void paymentPermissionsCombine() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1);
            pool.add(ManaColor.GREEN, 1, ManaProvenance.of(ManaSourceTrait.SNOW));
            ManaSpendContext snowAsAnyColor = ManaSpendContext.NONE
                    .withPermissions(ManaSpendPermissions.snowManaAsAnyColor());

            assertThat(new ManaCost("{R}{U}").canPay(pool,
                    snowAsAnyColor.withPermissions(WHITE_AS_RED.permissions()), 0, 0)).isTrue();
            assertThat(new ManaCost("{R}{U}").canPay(pool, snowAsAnyColor, 0, 0)).isFalse();
        }
    }

    @Nested
    @DisplayName("X paid with restricted colors")
    class XColorRestrictions {

        @Test
        @DisplayName("X may be paid only with mana of the allowed colors")
        void xOnlyWithAllowedColors() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 2);
            pool.add(ManaColor.GREEN, 1);
            ManaCost cost = new ManaCost("{X}{R}");
            Set<ManaColor> blackOrRed = Set.of(ManaColor.BLACK, ManaColor.RED);

            assertThat(cost.canPay(pool, ManaSpendContext.NONE, 1, blackOrRed, 0)).isTrue();
            assertThat(cost.canPay(pool, ManaSpendContext.NONE, 2, blackOrRed, 0)).isFalse();

            Map<ManaColor, Integer> spentOnX = cost.pay(pool, ManaSpendContext.NONE, 1, blackOrRed, 0, false);

            assertThat(spentOnX).containsEntry(ManaColor.RED, 1);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("Generic mana is paid with the colors X can't use")
        void genericLeavesTheColorsXNeeds() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLACK, 1);
            pool.add(ManaColor.GREEN, 1);
            ManaCost cost = new ManaCost("{X}{1}");

            assertThat(cost.canPay(pool, ManaSpendContext.NONE, 1, Set.of(ManaColor.BLACK), 0)).isTrue();
            Map<ManaColor, Integer> spentOnX = cost.pay(pool, ManaSpendContext.NONE, 1, Set.of(ManaColor.BLACK), 0, false);

            assertThat(spentOnX).containsEntry(ManaColor.BLACK, 1);
            assertThat(pool.getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Each allowed color can be spent on X at most once when the cost says so")
        void eachColorAtMostOnce() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 2);
            pool.add(ManaColor.BLUE, 1);
            ManaCost cost = new ManaCost("{X}");
            Set<ManaColor> allColors = Set.of(ManaColor.WHITE, ManaColor.BLUE, ManaColor.BLACK,
                    ManaColor.RED, ManaColor.GREEN);

            Map<ManaColor, Integer> spentOnX = cost.pay(pool, ManaSpendContext.NONE, 2, allColors, 0, true);

            assertThat(spentOnX).containsEntry(ManaColor.WHITE, 1).containsEntry(ManaColor.BLUE, 1);
            assertThat(pool.get(ManaColor.WHITE)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Checking agrees with paying")
    class CheckingAgreesWithPaying {

        private static final String[] SYMBOLS = {"{W}", "{U}", "{B}", "{R}", "{G}", "{C}", "{1}", "{S}",
                "{W/U}", "{B/G}", "{R/W}", "{2/W}", "{2/B}"};
        private static final ManaColor[] COLORS = ManaColor.values();

        @Test
        @DisplayName("A cost is payable exactly when some assignment of the pool's mana pays it, and paying spends one")
        void randomPoolsAndCosts() {
            Random random = new Random(20261216L);
            for (int round = 0; round < 3000; round++) {
                int[] plain = new int[COLORS.length];
                int[] snow = new int[COLORS.length];
                for (int c = 0; c < COLORS.length; c++) {
                    plain[c] = random.nextInt(3) == 0 ? random.nextInt(3) : 0;
                    snow[c] = random.nextInt(5) == 0 ? 1 : 0;
                }
                List<String> symbols = new ArrayList<>();
                int symbolCount = 1 + random.nextInt(4);
                for (int i = 0; i < symbolCount; i++) {
                    symbols.add(SYMBOLS[random.nextInt(SYMBOLS.length)]);
                }
                ManaCost cost = new ManaCost(String.join("", symbols));
                ManaPool pool = pool(plain, snow);
                Set<Integer> spendable = spendableAmounts(symbols, units(plain, snow));
                String description = symbols + " from plain " + Arrays.toString(plain)
                        + " snow " + Arrays.toString(snow);

                assertThat(cost.canPay(pool)).as(description).isEqualTo(!spendable.isEmpty());
                if (!spendable.isEmpty()) {
                    int before = pool.getTotalAllMana();
                    cost.pay(pool, ManaSpendContext.NONE, 0);
                    assertThat(spendable).as(description).contains(before - pool.getTotalAllMana());
                }
            }
        }

        private ManaPool pool(int[] plain, int[] snow) {
            ManaPool pool = new ManaPool();
            for (int c = 0; c < COLORS.length; c++) {
                if (plain[c] > 0) {
                    pool.add(COLORS[c], plain[c]);
                }
                if (snow[c] > 0) {
                    pool.add(COLORS[c], snow[c], ManaProvenance.of(ManaSourceTrait.SNOW));
                }
            }
            return pool;
        }

        /** Each unit as its color's ordinal, plus 100 when it is snow. */
        private List<Integer> units(int[] plain, int[] snow) {
            List<Integer> units = new ArrayList<>();
            for (int c = 0; c < COLORS.length; c++) {
                for (int i = 0; i < plain[c]; i++) {
                    units.add(c);
                }
                for (int i = 0; i < snow[c]; i++) {
                    units.add(100 + c);
                }
            }
            return units;
        }

        /** How many units the payments that pay {@code symbols} from {@code units} spend; empty when none does. */
        private Set<Integer> spendableAmounts(List<String> symbols, List<Integer> units) {
            Set<Integer> amounts = new HashSet<>();
            assign(symbols, 0, units, new boolean[units.size()], 0, amounts);
            return amounts;
        }

        private void assign(List<String> symbols, int index, List<Integer> units, boolean[] used,
                            int spent, Set<Integer> amounts) {
            if (index == symbols.size()) {
                amounts.add(spent);
                return;
            }
            String symbol = symbols.get(index);
            if (symbol.startsWith("{2/")) {
                ManaColor color = ManaColor.fromCode(symbol.substring(3, 4));
                List<String> asColor = new ArrayList<>(symbols);
                asColor.set(index, "{" + color.getCode() + "}");
                assign(asColor, index, units, used, spent, amounts);
                List<String> asGeneric = new ArrayList<>(symbols);
                asGeneric.set(index, "{1}");
                asGeneric.add(index, "{1}");
                assign(asGeneric, index, units, used, spent, amounts);
                return;
            }
            for (int u = 0; u < units.size(); u++) {
                if (!used[u] && pays(symbol, units.get(u))) {
                    used[u] = true;
                    assign(symbols, index + 1, units, used, spent + 1, amounts);
                    used[u] = false;
                }
            }
        }

        private boolean pays(String symbol, int unit) {
            ManaColor color = COLORS[unit % 100];
            return switch (symbol) {
                case "{1}" -> true;
                case "{S}" -> unit >= 100;
                case "{C}" -> color == ManaColor.COLORLESS;
                default -> symbol.contains(color.getCode()) && color != ManaColor.COLORLESS;
            };
        }
    }

    @Nested
    @DisplayName("Mana restricted by the shape of the cost or the symbols it pays")
    class CostShapeAndSymbolScope {

        @Test
        @DisplayName("Mana that can't pay generic costs pays colored symbols but not generic mana")
        void coloredCostManaPaysOnlyColoredSymbols() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.ColoredCosts().applyTo(pool, ManaColor.RED, 2);

            assertThat(new ManaCost("{R}{R}").canPay(pool)).isTrue();
            assertThat(new ManaCost("{1}{R}").canPay(pool)).isFalse();
            assertThat(new ManaCost("{X}{R}").canPay(pool, 1)).isFalse();
        }

        @Test
        @DisplayName("Mana that can't pay generic costs pays a {2/W} symbol only as its white half")
        void coloredCostManaPaysOnlyTheColoredHalfOfAMonocoloredHybrid() {
            ManaPool white = new ManaPool();
            new ManaRestriction.ColoredCosts().applyTo(white, ManaColor.WHITE, 1);
            ManaPool red = new ManaPool();
            new ManaRestriction.ColoredCosts().applyTo(red, ManaColor.RED, 2);

            assertThat(new ManaCost("{2/W}").canPay(white)).isTrue();
            assertThat(new ManaCost("{2/W}").canPay(red)).isFalse();
        }

        @Test
        @DisplayName("Mana that can't pay generic costs pays no legendary-source or snow symbol from such a source")
        void coloredCostManaPaysNoSourceSymbol() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.ColoredCosts().applyTo(pool, ManaColor.RED, 1,
                    ManaProvenance.of(ManaSourceTrait.LEGENDARY, ManaSourceTrait.SNOW));

            assertThat(new ManaCost("{R}").canPay(pool)).isTrue();
            assertThat(new ManaCost("{L}").canPay(pool)).isFalse();
            assertThat(new ManaCost("{S}").canPay(pool)).isFalse();
        }

        @Test
        @DisplayName("Mana that can't pay generic costs is spent on colored symbols before unrestricted mana")
        void coloredCostManaSpentOnColoredSymbolsFirst() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 1);
            new ManaRestriction.ColoredCosts().applyTo(pool, ManaColor.RED, 1);

            new ManaCost("{1}{R}").pay(pool, ManaSpendContext.NONE, 0);

            assertThat(pool.getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Mana for costs with {X} pays any part of such a cost and nothing of a cost without {X}")
        void xCostManaPaysAnyPartOfAnXCost() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.XCosts().applyTo(pool, ManaColor.COLORLESS, 3);

            assertThat(new ManaCost("{3}").canPay(pool)).isFalse();
            assertThat(new ManaCost("{X}{2}").canPay(pool, 0)).isTrue();
            assertThat(new ManaCost("{X}{2}").canPay(pool, 1)).isTrue();
            assertThat(new ManaCost("{2}").asAnnouncedXCost().canPay(pool)).isTrue();

            new ManaCost("{X}{1}").pay(pool, ManaSpendContext.NONE, 1);

            assertThat(pool.getRestrictedMana(ManaRestriction.XCosts.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
        }

        @Test
        @DisplayName("Cumulative-upkeep-only mana pays a cumulative upkeep cost, not a cost with {X}")
        void cumulativeUpkeepManaPaysOnlyCumulativeUpkeep() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.CumulativeUpkeepCosts().applyTo(pool, ManaColor.BLUE, 1);

            assertThat(new ManaCost("{X}{U}").canPay(pool, 0)).isFalse();
            assertThat(new ManaCost("{U}", true).canPayResolutionCost(pool)).isTrue();
        }
    }

    @Nested
    @DisplayName("Mana restricted by a spell's characteristics")
    class SpellCharacteristicRestrictions {

        @Test
        @DisplayName("Creature-spell mana can't pay a cost whose payment doesn't accept it")
        void creatureSpellManaNeedsAnAcceptingPayment() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.CreatureSpells().applyTo(pool, ManaColor.GREEN, 1);

            assertThat(new ManaCost("{G}").canPay(pool)).isFalse();
        }

        @Test
        @DisplayName("A payment that accepts creature-spell mana spends it before plain mana")
        void acceptedCreatureSpellManaIsSpentFirst() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.CreatureSpells().applyTo(pool, ManaColor.GREEN, 1);
            pool.add(ManaColor.GREEN, 1);

            new ManaCost("{G}").pay(pool,
                    ManaSpendContext.NONE.acceptingRestrictions(Set.of(new ManaRestriction.CreatureSpells())), 0);

            assertThat(pool.getRestrictedMana(ManaRestriction.CreatureSpells.class::isInstance, ManaColor.GREEN)).isZero();
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("A reduction greater than the generic mana of the cost")
    class UnusedReduction {

        private final ManaCost free = new ManaCost("{1}{G}").reducedBy(new ManaCost("{W}{U}{B}{R}{G}"));

        @Test
        @DisplayName("Takes off the generic mana a cost increase adds, and no more")
        void takesOffIncrease() {
            assertThat(free.getManaValue()).isZero();
            assertThat(free.getUnusedReduction()).isEqualTo(3);
            assertThat(free.canPay(new ManaPool(), ManaSpendContext.NONE, 0, 3)).isTrue();
            assertThat(free.canPay(new ManaPool(), ManaSpendContext.NONE, 0, 4)).isFalse();
            assertThat(free.increasedBy(new ManaCost("{4}")).getGenericCost()).isEqualTo(1);
        }

        @Test
        @DisplayName("Takes mana off X")
        void takesOffX() {
            ManaPool pool = poolOf(ManaColor.GREEN, 1);
            ManaCost cost = new ManaCost("{X}{R}").reducedBy(new ManaCost("{R}{U}{U}"));

            assertThat(cost.calculateMaxX(pool, ManaSpendContext.NONE, 0)).isEqualTo(3);
            cost.pay(pool, ManaSpendContext.NONE, 3);

            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("Takes mana off X that only some colors may pay, and the mana spent on X is what was paid")
        void takesOffRestrictedX() {
            ManaPool pool = poolOf(ManaColor.WHITE, 1);
            ManaCost cost = new ManaCost("{X}");

            assertThat(cost.calculateMaxX(pool, ManaSpendContext.NONE, EnumSet.of(ManaColor.WHITE), -2)).isEqualTo(3);
            assertThat(cost.pay(pool, ManaSpendContext.NONE, 3, EnumSet.of(ManaColor.WHITE), -2, false)).isEqualTo(Map.of(ManaColor.WHITE, 1));
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("Never takes off colored mana, even when mana of any type pays the cost")
        void leavesColoredMana() {
            ManaCost cost = new ManaCost("{1}{G}");

            assertThat(cost.canPayAsGeneric(new ManaPool(), 0, -3)).isFalse();
            assertThat(cost.canPayAsGeneric(poolOf(ManaColor.RED, 1), 0, -3)).isTrue();
        }

        @Test
        @DisplayName("Takes off what convoke would pay of a cost increase")
        void takesOffConvokedIncrease() {
            assertThat(free.canPayWithConvoke(new ManaPool(), 4, List.of(ManaColor.GREEN))).isTrue();
            assertThat(free.canPayWithConvoke(new ManaPool(), 5, List.of(ManaColor.GREEN))).isFalse();
        }

        @Test
        @DisplayName("Is dropped from a cost defined as another one reduced")
        void droppedFromDefinedCost() {
            ManaCost defined = free.withoutUnusedReduction();

            assertThat(defined.canPay(new ManaPool(), ManaSpendContext.NONE, 0, 1)).isFalse();
        }

        private ManaPool poolOf(ManaColor color, int amount) {
            ManaPool pool = new ManaPool();
            pool.add(color, amount);
            return pool;
        }
    }
}
