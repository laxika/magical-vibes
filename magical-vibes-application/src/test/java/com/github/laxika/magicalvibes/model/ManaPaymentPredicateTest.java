package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.ManaSpendContext.Purpose;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ManaPaymentPredicateTest {

    @Test
    @DisplayName("Spells accepts every spell payment, and other payments that aren't classified, only without a filter")
    void spellsAcceptsEverySpellPayment() {
        ManaPaymentPredicate anySpell = new ManaPaymentPredicate.Spells(null);
        ManaPaymentPredicate legendary = new ManaPaymentPredicate.Spells(new CardSupertypePredicate(CardSupertype.LEGENDARY));

        assertThat(anySpell.acceptsEvery(Purpose.SPELL)).isTrue();
        assertThat(anySpell.acceptsEvery(Purpose.OTHER)).isTrue();
        assertThat(anySpell.acceptsNone(Purpose.ABILITY)).isTrue();
        assertThat(legendary.acceptsEvery(Purpose.SPELL)).isFalse();
        assertThat(legendary.acceptsNone(Purpose.SPELL)).isFalse();
    }

    @Test
    @DisplayName("Abilities accepts every ability payment only without a kind or source filter")
    void abilitiesAcceptsEveryAbilityPayment() {
        assertThat(new ManaPaymentPredicate.Abilities(null, null).acceptsEvery(Purpose.ABILITY)).isTrue();
        assertThat(new ManaPaymentPredicate.Abilities(ManaPaidFor.AbilityKind.POWER_UP, null)
                .acceptsEvery(Purpose.ABILITY)).isFalse();
        assertThat(new ManaPaymentPredicate.Abilities(null, new PermanentIsLandPredicate())
                .acceptsNone(Purpose.SPECIAL_ACTION)).isTrue();
    }

    @Test
    @DisplayName("Your commander is never every spell, and no other kind of payment")
    void commanderSpells() {
        ManaPaymentPredicate commander = new ManaPaymentPredicate.CommanderSpells();

        assertThat(commander.acceptsEvery(Purpose.SPELL)).isFalse();
        assertThat(commander.acceptsNone(Purpose.SPELL)).isFalse();
        assertThat(commander.acceptsNone(Purpose.RESOLUTION_COST)).isTrue();
    }

    @Test
    @DisplayName("Not swaps what it accepts every time and never")
    void notSwaps() {
        ManaPaymentPredicate notSpells = new ManaPaymentPredicate.Not(new ManaPaymentPredicate.Spells(null));

        assertThat(notSpells.acceptsEvery(Purpose.ABILITY)).isTrue();
        assertThat(notSpells.acceptsEvery(Purpose.SPECIAL_ACTION)).isTrue();
        assertThat(notSpells.acceptsNone(Purpose.SPELL)).isTrue();
    }

    @Test
    @DisplayName("AnyOf accepts every payment one option does and none that every option rejects")
    void anyOfCombines() {
        ManaPaymentPredicate spellsOrSpecialActions = new ManaPaymentPredicate.AnyOf(List.of(
                new ManaPaymentPredicate.Spells(null), new ManaPaymentPredicate.SpecialActions()));

        assertThat(spellsOrSpecialActions.acceptsEvery(Purpose.SPELL)).isTrue();
        assertThat(spellsOrSpecialActions.acceptsEvery(Purpose.SPECIAL_ACTION)).isTrue();
        assertThat(spellsOrSpecialActions.acceptsNone(Purpose.ABILITY)).isTrue();
        assertThat(new ManaPaymentPredicate.ResolutionCosts().acceptsEvery(Purpose.RESOLUTION_COST)).isTrue();
    }

    @Test
    @DisplayName("Costs with {X} are accepted by the shape of the cost being paid, whatever kind of payment it is")
    void costsWithXJudgedByCostShape() {
        ManaPaymentPredicate costsWithX = new ManaPaymentPredicate.CostsWithX();

        assertThat(costsWithX.acceptsCost(new ManaSpendContext.CostShape(true, false))).isTrue();
        assertThat(costsWithX.acceptsCost(ManaSpendContext.CostShape.NONE)).isFalse();
        assertThat(costsWithX.acceptsEvery(Purpose.ABILITY)).isFalse();
        assertThat(costsWithX.acceptsNone(Purpose.RESOLUTION_COST)).isFalse();
    }

    @Test
    @DisplayName("Cumulative upkeep costs are accepted only by a cumulative upkeep cost and never by a spell")
    void cumulativeUpkeepCostsJudgedByCostShape() {
        ManaPaymentPredicate upkeep = new ManaPaymentPredicate.CumulativeUpkeepCosts();

        assertThat(upkeep.acceptsCost(new ManaSpendContext.CostShape(false, true))).isTrue();
        assertThat(upkeep.acceptsCost(new ManaSpendContext.CostShape(true, false))).isFalse();
        assertThat(upkeep.acceptsNone(Purpose.SPELL)).isTrue();
        assertThat(upkeep.acceptsNone(Purpose.RESOLUTION_COST)).isFalse();
    }

    @Test
    @DisplayName("Kicked spells need the spell judged in full, and accept no payment that isn't a spell")
    void kickedSpellsNeedTheSpell() {
        ManaPaymentPredicate kicked = new ManaPaymentPredicate.KickedSpells();

        assertThat(kicked.acceptsEvery(Purpose.SPELL)).isFalse();
        assertThat(kicked.acceptsNone(Purpose.SPELL)).isFalse();
        assertThat(kicked.acceptsNone(Purpose.ABILITY)).isTrue();
        assertThat(kicked.acceptsCost(new ManaSpendContext.CostShape(true, true))).isFalse();
    }

    @Test
    @DisplayName("All payments accepts every payment; an option about the cost's shape makes any-of accept that shape")
    void allPaymentsAndAnyOfShape() {
        assertThat(new ManaPaymentPredicate.AllPayments().acceptsEvery(Purpose.ABILITY)).isTrue();
        ManaPaymentPredicate kickedOrX = new ManaPaymentPredicate.AnyOf(List.of(
                new ManaPaymentPredicate.KickedSpells(), new ManaPaymentPredicate.CostsWithX()));

        assertThat(kickedOrX.acceptsCost(new ManaSpendContext.CostShape(true, false))).isTrue();
        assertThat(kickedOrX.acceptsCost(ManaSpendContext.CostShape.NONE)).isFalse();
        assertThat(new ManaPaymentPredicate.Not(new ManaPaymentPredicate.CostsWithX())
                .acceptsCost(ManaSpendContext.CostShape.NONE)).isFalse();
    }
}
