package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link ManaCost}, focused on correctly handling multi-{X} costs
 * such as White Sun's Zenith ({X}{X}{X}{W}), where the chosen X is multiplied by
 * the number of {X} symbols to determine the actual generic mana that must be paid.
 */
class ManaCostTest {

    @Test
    void artifactRestrictedManaPaysColoredAndGenericCostsWithModifiers() {
        ManaPool pool = new ManaPool();
        pool.addArtifactOnlyMana(ManaColor.BLUE, 3);
        ManaCost cost = new ManaCost("{1}{U}");

        assertThat(cost.canPayWithAdditionalGenericCost(pool, 0, 1,
                true, false, false, false, false)).isTrue();
        cost.payWithAdditionalGenericCost(pool, 0, 1,
                true, false, false, false, false);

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
        assertThat(new ManaCost("{X}{R}").canPayWithAdditionalGenericCost(pool, 0, 0)).isTrue();
        assertThat(new ManaCost("{X}{R}").canPayWithAdditionalGenericCost(pool, 1, 0)).isFalse();
    }

    @Test
    void cumulativeUpkeepManaContributesToThePaymentTotal() {
        ManaPool pool = new ManaPool();
        pool.addCumulativeUpkeepOnlyColored(ManaColor.BLUE, 1);
        pool.addCumulativeUpkeepOnlyColorless(1);
        ManaCost upkeep = new ManaCost("{1}{U}", true);

        assertThat(new ManaCost("{1}{U}").canPay(pool)).isFalse();
        assertThat(upkeep.canPay(pool)).isTrue();
        assertThat(upkeep.canPayWithAdditionalGenericCost(pool, 0, 0)).isTrue();
        upkeep.pay(pool);
        assertThat(pool.getTotalAllMana()).isZero();
    }

    @Nested
    @DisplayName("Mana that can't be spent to cast nonartifact spells")
    class NonartifactSpellProhibitedMana {

        @Test
        @DisplayName("Pays a resolution-time cost, which plain spell payment can't")
        void paysResolutionCost() {
            ManaPool pool = new ManaPool();
            pool.addNonartifactSpellProhibitedMana(ManaColor.BLUE, 1);
            pool.add(ManaColor.COLORLESS, 2);
            ManaCost cost = new ManaCost("{3}");

            assertThat(cost.canPay(pool)).isFalse();
            assertThat(cost.canPayResolutionCost(pool)).isTrue();

            cost.payResolutionCost(pool);

            assertThat(pool.getTotalAllMana()).isZero();
            assertThat(pool.getNonartifactSpellProhibitedMana(ManaColor.BLUE)).isZero();
        }

        @Test
        @DisplayName("Unspent mana returns to its restricted bucket after a resolution-time payment")
        void unspentManaStaysRestricted() {
            ManaPool pool = new ManaPool();
            pool.addNonartifactSpellProhibitedMana(ManaColor.BLUE, 2);

            new ManaCost("{1}").payResolutionCost(pool);

            assertThat(pool.get(ManaColor.BLUE)).isZero();
            assertThat(pool.getArtifactSpellOrAbilityOnlyMana(ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.getNonartifactSpellProhibitedMana(ManaColor.BLUE)).isEqualTo(1);
        }

        @Test
        @DisplayName("Artifact-spell-or-ability-only mana can't pay a resolution-time cost")
        void artifactSpellOrAbilityManaCannotPayResolutionCost() {
            ManaPool pool = new ManaPool();
            pool.addArtifactSpellOrAbilityOnlyMana(ManaColor.BLUE, 1);

            assertThat(new ManaCost("{1}").canPayResolutionCost(pool)).isFalse();
        }

        @Test
        @DisplayName("An artifact spell spends artifact-spell-or-ability-only mana before the broader mana")
        void artifactSpellSpendsNarrowerManaFirst() {
            ManaPool pool = new ManaPool();
            pool.addArtifactSpellOrAbilityOnlyMana(ManaColor.BLUE, 1);
            pool.addNonartifactSpellProhibitedMana(ManaColor.BLUE, 1);

            new ManaCost("{1}").pay(pool, 0, true);

            assertThat(pool.getArtifactSpellOrAbilityOnlyMana(ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.getNonartifactSpellProhibitedMana(ManaColor.BLUE)).isEqualTo(1);
        }

        @Test
        @DisplayName("An ability payment keeps the broader mana when only part of the bucket is spent")
        void abilityPaymentKeepsBroaderMana() {
            ManaPool pool = new ManaPool();
            pool.addArtifactSpellOrAbilityOnlyMana(ManaColor.BLUE, 1);
            pool.addNonartifactSpellProhibitedMana(ManaColor.BLUE, 1);

            pool.promoteAbilityOnlyMana();
            new ManaCost("{1}").pay(pool);
            pool.restorePromotedAbilityOnlyMana();

            assertThat(pool.getArtifactSpellOrAbilityOnlyMana(ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.getNonartifactSpellProhibitedMana(ManaColor.BLUE)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Resolution-time cost payment")
    class ResolutionCostPayment {

        @Test
        @DisplayName("Powerstone and Thran Turbine mana pay a resolution-time cost")
        void powerstoneAndSpellProhibitedManaPay() {
            ManaPool pool = new ManaPool();
            pool.addPowerstoneOnlyColorless(1, true);
            pool.addSpellProhibitedMana(ManaColor.COLORLESS, 2);
            ManaCost cost = new ManaCost("{3}");

            assertThat(cost.canPay(pool)).isFalse();
            assertThat(cost.canPayResolutionCost(pool)).isTrue();

            cost.payResolutionCost(pool);

            assertThat(pool.getTotalAllMana()).isZero();
            assertThat(pool.getPersistentPowerstoneOnlyColorless()).isZero();
        }

        @Test
        @DisplayName("Spend-only-on-abilities mana can't pay a resolution-time cost")
        void abilityOnlyManaCannotPay() {
            ManaPool pool = new ManaPool();
            pool.addAbilityOnlyMana(ManaColor.COLORLESS, 1);

            assertThat(new ManaCost("{1}").canPayResolutionCost(pool)).isFalse();
            assertThat(new ManaCost("{X}").calculateMaxXForResolutionCost(pool)).isZero();
        }

        @Test
        @DisplayName("A resolution-time {X} counts Powerstone mana and spends it before regular mana")
        void xPaymentUsesPowerstoneMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS, 1);
            pool.addPowerstoneOnlyColorless(2);
            pool.addAbilityOnlyMana(ManaColor.COLORLESS, 1);
            ManaCost cost = new ManaCost("{X}");

            assertThat(cost.calculateMaxXForResolutionCost(pool)).isEqualTo(3);

            cost.payResolutionCost(pool, 2);

            assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(1);
            assertThat(pool.getPowerstoneOnlyColorless()).isZero();
            assertThat(pool.getAbilityOnlyMana(ManaColor.COLORLESS)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Special-action payment")
    class SpecialActionPayment {

        @Test
        @DisplayName("Mana barred only from casting (nonartifact) spells pays a special action")
        void spellProhibitedManaPaysSpecialAction() {
            ManaPool pool = new ManaPool();
            pool.addNonartifactSpellProhibitedMana(ManaColor.BLUE, 1);
            pool.addSpellProhibitedMana(ManaColor.COLORLESS, 1);
            pool.addPowerstoneOnlyColorless(1);
            ManaCost cost = new ManaCost("{3}");

            assertThat(cost.canPay(pool)).isFalse();
            assertThat(cost.canPayForSpecialAction(pool)).isTrue();

            cost.payForSpecialAction(pool);

            assertThat(pool.getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Spend-only-on-abilities and artifact-spell-or-ability mana can't pay a special action")
        void narrowerRestrictedManaCannotPaySpecialAction() {
            ManaPool pool = new ManaPool();
            pool.addAbilityOnlyMana(ManaColor.COLORLESS, 1);
            pool.addArtifactSpellOrAbilityOnlyMana(ManaColor.BLUE, 1);

            assertThat(new ManaCost("{1}").canPayForSpecialAction(pool)).isFalse();
            assertThat(new ManaCost("{2}").canPayForForetell(pool)).isFalse();
        }

        @Test
        @DisplayName("Restricted mana is spent before regular mana and the rest returns to its bucket")
        void restrictedManaSpentFirst() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS, 1);
            pool.addAbilityOnlyMana(ManaColor.COLORLESS, 1);
            pool.addSpellProhibitedMana(ManaColor.COLORLESS, 2);

            new ManaCost("{1}").payForSpecialAction(pool);

            assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(1);
            assertThat(pool.getAbilityOnlyMana(ManaColor.COLORLESS)).isEqualTo(2);
            assertThat(pool.getSpellProhibitedMana(ManaColor.COLORLESS)).isEqualTo(1);
        }

        @Test
        @DisplayName("Persistent Powerstone mana is kept over Powerstone mana that drains")
        void persistentPowerstoneManaKept() {
            ManaPool pool = new ManaPool();
            pool.addPowerstoneOnlyColorless(1, false);
            pool.addPowerstoneOnlyColorless(1, true);

            new ManaCost("{1}").payForSpecialAction(pool);

            assertThat(pool.getPowerstoneOnlyColorless()).isEqualTo(1);
            assertThat(pool.getPersistentPowerstoneOnlyColorless()).isEqualTo(1);
        }

        @Test
        @DisplayName("An ability payment keeps the mana that could also pay a special action")
        void abilityPaymentKeepsSpellProhibitedMana() {
            ManaPool pool = new ManaPool();
            pool.addAbilityOnlyMana(ManaColor.COLORLESS, 1);
            pool.addSpellProhibitedMana(ManaColor.COLORLESS, 1);

            pool.promoteAbilityOnlyMana();
            new ManaCost("{1}").pay(pool);
            pool.restorePromotedAbilityOnlyMana();

            assertThat(pool.getAbilityOnlyMana(ManaColor.COLORLESS)).isEqualTo(1);
            assertThat(pool.getSpellProhibitedMana(ManaColor.COLORLESS)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Snow mana color permission")
    class SnowManaColorPermission {

        @Test
        void snowColorlessManaCanPayAColoredAndGenericCostWhenPermitted() {
            ManaPool pool = new ManaPool();
            pool.addSnowMana(ManaColor.COLORLESS, 2);
            pool.setSnowManaSpendableAsAnyColor(true);
            ManaCost cost = new ManaCost("{1}{G}");

            assertThat(cost.canPayWithAdditionalGenericCost(pool, 0, 0)).isTrue();

            cost.payWithAdditionalGenericCost(pool, 0, 0);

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
            pool.addSnowMana(ManaColor.GREEN, 2);
            pool.add(ManaColor.GREEN, 1);

            pool.beginSpendLog();
            new ManaCost("{S}{G}").pay(pool, 0);
            ManaPayment spent = pool.endSpendLog();

            assertThat(spent.count(ManaSourceTrait.SNOW)).isEqualTo(1);
            assertThat(pool.getSnowMana(ManaColor.GREEN)).isEqualTo(1);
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
        @DisplayName("A cost payable only with basic-land mana spends only mana from basic lands")
        void basicLandOnlyPaymentSpendsBasicLandMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 2);
            pool.add(ManaColor.RED, 2, ManaProvenance.of(ManaSourceTrait.BASIC_LAND, ManaSourceTrait.SNOW));
            ManaCost cost = new ManaCost("{1}{R}");

            assertThat(cost.canPayBasicLandOnly(pool)).isTrue();
            pool.beginSpendLog();
            cost.payBasicLandOnly(pool, 0, 0);
            ManaPayment spent = pool.endSpendLog();

            assertThat(pool.getBasicLandManaTotal()).isZero();
            assertThat(pool.get(ManaColor.RED)).isEqualTo(2);
            assertThat(spent.count(ManaSourceTrait.SNOW)).isEqualTo(2);
            assertThat(cost.canPayBasicLandOnly(pool)).isFalse();
        }

        @Test
        @DisplayName("A cost payable only with creature mana spends only mana from creatures")
        void creatureOnlyPaymentSpendsCreatureMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 2);
            pool.add(ManaColor.GREEN, 1, ManaProvenance.of(ManaSourceTrait.CREATURE));
            pool.add(ManaColor.WHITE, 1, ManaProvenance.of(ManaSourceTrait.CREATURE));
            ManaCost cost = new ManaCost("{1}{G}");

            assertThat(cost.canPayCreatureOnly(pool)).isTrue();
            cost.payCreatureOnly(pool, 0);

            assertThat(pool.getCreatureManaTotal()).isZero();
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
            cost.pay(pool, 0);

            assertThat(pool.getTotal()).isZero();
            pool.add(ManaColor.BLUE, 2);
            assertThat(cost.canPay(pool, 0)).isFalse();
        }

        @Test
        @DisplayName("Mana spent as though it were red is recorded as the white Treasure mana it is (CR 609.4b)")
        void whiteSpentAsRedIsRecordedAsWhite() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1, ManaProvenance.of(ManaSourceTrait.TREASURE));
            pool.setWhiteSpendableAsRed(true);

            pool.beginSpendLog();
            new ManaCost("{R}").pay(pool, 0);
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
    @DisplayName("payPhyrexianManaAuto")
    class PayPhyrexianManaAuto {

        @Test
        @DisplayName("pays with mana when the rest of the cost stays payable")
        void paysWithManaWhenRestStaysPayable() {
            // Birthing Pod ability: {1}{G/P} with {G}{G} in pool — pay {G/P} with one G, {1} with the other
            ManaCost cost = new ManaCost("{1}{G/P}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 2);

            int lifeCost = cost.payPhyrexianManaAuto(pool, 0);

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

            int lifeCost = cost.payPhyrexianManaAuto(pool, 0);

            assertThat(lifeCost).isEqualTo(2);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(cost.canPay(pool, 0)).isTrue();
        }

        @Test
        @DisplayName("pays with life when the pool has no matching mana")
        void paysWithLifeWhenNoMatchingMana() {
            ManaCost cost = new ManaCost("{G/P}");
            ManaPool pool = new ManaPool();

            assertThat(cost.payPhyrexianManaAuto(pool, 0)).isEqualTo(2);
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

            int lifeCost = cost.payPhyrexianManaAuto(pool, 0);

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

            cost.pay(pool, 3);

            assertThat(pool.getTotal()).isZero();
        }

        @Test
        void singleXPayingX3DrainsFourMana() {
            ManaCost cost = new ManaCost("{X}{R}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 10);

            cost.pay(pool, 3);

            // 1 colored + 3 generic consumed, 6 remain.
            assertThat(pool.getTotal()).isEqualTo(6);
        }

        @Test
        void doubleXPayingX2DrainsFiveMana() {
            ManaCost cost = new ManaCost("{X}{X}{R}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 10);

            cost.pay(pool, 2);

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
            assertThat(cost.calculateMaxX(pool)).isZero();
        }

        @Test
        void singleXMaxXIsRemainingMana() {
            ManaCost cost = new ManaCost("{X}{R}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 6);
            // 1 mana goes to {R}, 5 remain for X.
            assertThat(cost.calculateMaxX(pool)).isEqualTo(5);
        }

        @Test
        void whiteSunsZenithWithTenWhiteMaxXIsThree() {
            // Prior to the fix this returned 9 (because X was counted once).
            ManaCost cost = new ManaCost("{X}{X}{X}{W}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 10);
            assertThat(cost.calculateMaxX(pool)).isEqualTo(3);
        }

        @Test
        void doubleXWithFiveRedMaxXIsTwo() {
            // {X}{X}{R} with 5 red: 1 for {R}, 4 remain / 2 = maxX=2.
            ManaCost cost = new ManaCost("{X}{X}{R}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 5);
            assertThat(cost.calculateMaxX(pool)).isEqualTo(2);
        }

        @Test
        void hybridSymbolsReduceMaxX() {
            ManaCost cost = new ManaCost("{X}{G/U}{G/U}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLUE, 2);
            pool.add(ManaColor.GREEN, 1);

            assertThat(cost.calculateMaxX(pool)).isEqualTo(1);
        }

        @Test
        void tripleXWithSevenColorlessMaxXIsTwo() {
            // {X}{X}{X}{1} with 7 colorless: 1 generic + 6 for X, 6/3 = 2.
            ManaCost cost = new ManaCost("{X}{X}{X}{1}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS, 7);
            assertThat(cost.calculateMaxX(pool)).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("flashback multi-X")
    class FlashbackMultiX {

        @Test
        void flashbackDoubleXPayingX2DrainsFiveFromRegularPool() {
            ManaCost cost = new ManaCost("{X}{X}{R}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 6);

            assertThat(cost.canPayFlashback(pool, 2)).isTrue();
            cost.payFlashback(pool, 2);
            assertThat(pool.getTotal()).isEqualTo(1);
        }

        @Test
        void flashbackDoubleXPayingX2WithFourTotalIsInsufficient() {
            ManaCost cost = new ManaCost("{X}{X}{R}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 4);
            assertThat(cost.canPayFlashback(pool, 2)).isFalse();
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

            assertThat(cost.canPay(pool, 2, ManaColor.BLACK, 0)).isTrue();
            cost.pay(pool, 2, ManaColor.BLACK, 0);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        void xColorRestrictedDoubleXPayingX2WithThreeBlackIsInsufficient() {
            ManaCost cost = new ManaCost("{X}{X}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLACK, 3);
            assertThat(cost.canPay(pool, 2, ManaColor.BLACK, 0)).isFalse();
        }

        @Test
        void xColorRestrictedDoubleXCalculateMaxXHalvesAvailableMana() {
            // Prior to the fix this returned the full restricted total.
            ManaCost cost = new ManaCost("{X}{X}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLACK, 6);
            assertThat(cost.calculateMaxX(pool, ManaColor.BLACK, 0)).isEqualTo(3);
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

            cost.payWithConvoke(pool, 0, List.of(ManaColor.GREEN));

            assertThat(pool.getTotal()).isZero();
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
            assertThat(cost.payPhyrexianManaAuto(red, 0)).isZero();
            assertThat(red.get(ManaColor.RED)).isEqualTo(1);

            ManaPool noColor = new ManaPool();
            noColor.add(ManaColor.COLORLESS, 1);
            assertThat(cost.canPay(noColor, 0)).isTrue();
            assertThat(cost.payPhyrexianManaAuto(noColor, 0)).isEqualTo(2);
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

            cost.pay(pool, 0);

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
            cost.pay(pool, 0);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        void monocoloredHybridPaidWithSingleColoredMana() {
            // {2/W} with one white: pay the cheaper colored side.
            ManaCost cost = new ManaCost("{2/W}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1);
            assertThat(cost.canPay(pool, 0)).isTrue();
            cost.pay(pool, 0);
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
            cost.pay(pool, 0);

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
            cost.pay(pool, 0);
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
            cost.pay(pool, 0);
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
            cost.pay(pool, 0, false, false, false, false, false);
            assertThat(pool.getTotal()).isZero();

            // The subtype/creature-spell context path is a separate implementation.
            ManaPool restrictedCtxPool = new ManaPool();
            restrictedCtxPool.add(ManaColor.RED, 1);
            restrictedCtxPool.add(ManaColor.GREEN, 1);
            cost.pay(restrictedCtxPool, 0, false, false, false, false, false, null, null, true);
            assertThat(restrictedCtxPool.getTotal()).isZero();
        }

        @Test
        @DisplayName("Context-aware pay still charges generic alongside a hybrid pip")
        void contextAwarePayChargesGenericAndHybrid() {
            ManaCost cost = new ManaCost("{1}{W/B}");

            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1);
            pool.add(ManaColor.BLACK, 1);

            cost.pay(pool, 0, false, false, false, false, false);

            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("Subtype-or-planeswalker restricted mana pays only matching spell costs")
        void subtypeOrPlaneswalkerRestrictedManaPaysMatchingSpell() {
            ManaRestriction.SubtypeOrPlaneswalkerSpells restriction =
                    new ManaRestriction.SubtypeOrPlaneswalkerSpells(CardSubtype.ELEMENTAL, CardSubtype.CHANDRA);
            ManaPool pool = new ManaPool();
            pool.addSubtypeOrPlaneswalkerSpellMana(restriction, ManaColor.RED, 1);
            ManaCost cost = new ManaCost("{R}");

            assertThat(cost.canPay(pool, 0, false, false, false, false, false,
                    null, null, false, false, false, java.util.Set.of(restriction))).isTrue();
            cost.pay(pool, 0, false, false, false, false, false,
                    null, null, false, false, false, java.util.Set.of(restriction));
            assertThat(pool.getTotalAllMana()).isZero();
            assertThat(cost.canPay(pool, 0)).isFalse();
        }

        @Test
        @DisplayName("Subtype-or-planeswalker restricted mana pays hybrid spell costs")
        void subtypeOrPlaneswalkerRestrictedManaPaysHybridSpell() {
            ManaRestriction.SubtypeOrPlaneswalkerSpells restriction =
                    new ManaRestriction.SubtypeOrPlaneswalkerSpells(CardSubtype.ELEMENTAL, CardSubtype.CHANDRA);
            ManaPool pool = new ManaPool();
            pool.addSubtypeOrPlaneswalkerSpellMana(restriction, ManaColor.RED, 1);
            ManaCost cost = new ManaCost("{R/G}");

            assertThat(cost.canPay(pool, 0, false, false, false, false, false,
                    null, null, false, false, false, java.util.Set.of(restriction))).isTrue();
            cost.pay(pool, 0, false, false, false, false, false,
                    null, null, false, false, false, java.util.Set.of(restriction));
            assertThat(pool.getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Context-aware canPay enforces a color hybrid pip (e.g. an activated ability cost)")
        void contextAwareCanPayEnforcesHybrid() {
            // The context overload (used by ability activation) must not treat {U/B} as free.
            ManaCost cost = new ManaCost("{U/B}");

            ManaPool empty = new ManaPool();
            assertThat(cost.canPay(empty, 0, false, false, false, false, false, null, null)).isFalse();

            ManaPool blue = new ManaPool();
            blue.add(ManaColor.BLUE, 1);
            assertThat(cost.canPay(blue, 0, false, false, false, false, false, null, null)).isTrue();

            ManaPool black = new ManaPool();
            black.add(ManaColor.BLACK, 1);
            assertThat(cost.canPay(black, 0, false, false, false, false, false, null, null)).isTrue();

            ManaPool offColor = new ManaPool();
            offColor.add(ManaColor.RED, 1);
            assertThat(cost.canPay(offColor, 0, false, false, false, false, false, null, null)).isFalse();
        }

        @Test
        @DisplayName("Context-aware canPay makes a hybrid pip compete with generic for the same mana")
        void contextAwareHybridReservesGeneric() {
            // {1}{U/B}: one blue can only cover one of the two pips, so a single blue is not enough.
            ManaCost cost = new ManaCost("{1}{U/B}");

            ManaPool one = new ManaPool();
            one.add(ManaColor.BLUE, 1);
            assertThat(cost.canPay(one, 0, false, false, false, false, false, null, null)).isFalse();

            ManaPool two = new ManaPool();
            two.add(ManaColor.BLUE, 1);
            two.add(ManaColor.COLORLESS, 1);
            assertThat(cost.canPay(two, 0, false, false, false, false, false, null, null)).isTrue();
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

            assertThat(new ManaCost("{2}{C}").canPayWithSpending(pool, 0, AnyManaSpending.ANY_TYPE)).isTrue();
        }

        @Test
        @DisplayName("Mana spent as though any color leaves a {C} symbol to colorless mana")
        void asThoughAnyColorLeavesColorlessSymbol() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 3);
            ManaCost cost = new ManaCost("{2}{C}");

            assertThat(cost.canPayWithSpending(pool, 0, AnyManaSpending.AS_THOUGH_ANY_COLOR)).isFalse();
            pool.add(ManaColor.COLORLESS, 1);
            assertThat(cost.canPayWithSpending(pool, 0, AnyManaSpending.AS_THOUGH_ANY_COLOR)).isTrue();
        }

        @Test
        @DisplayName("Mana spent as though any color pays colored symbols, and a tax is added")
        void asThoughAnyColorPaysColoredSymbolsWithTax() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 2);
            ManaCost cost = new ManaCost("{U}{U}");

            assertThat(cost.canPayWithSpending(pool, 0, AnyManaSpending.NONE)).isFalse();
            assertThat(cost.canPayWithSpending(pool, 0, AnyManaSpending.AS_THOUGH_ANY_COLOR)).isTrue();
            assertThat(cost.canPayWithSpending(pool, 1, AnyManaSpending.AS_THOUGH_ANY_COLOR)).isFalse();
        }
    }
}
