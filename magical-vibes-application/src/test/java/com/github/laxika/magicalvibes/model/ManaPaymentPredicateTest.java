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
}
