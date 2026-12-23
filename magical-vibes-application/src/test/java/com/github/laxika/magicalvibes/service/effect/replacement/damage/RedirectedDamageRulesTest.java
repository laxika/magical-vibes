package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RedirectedDamageRulesTest {

    @Test
    @DisplayName("Global and source-side effects stay spent, whatever their instance or portion")
    void sourceSideEffectsStaySpent() {
        assertThat(RedirectedDamageRules.staysSpent("GlobalDamageMultiplier:3f1c")).isTrue();
        assertThat(RedirectedDamageRules.staysSpent("SourceBonus")).isTrue();
        assertThat(RedirectedDamageRules.staysSpent("SourceMultiplier@a1b2")).isTrue();
        assertThat(RedirectedDamageRules.staysSpent("SpellDamageReduction:9e@a1b2")).isTrue();
    }

    @Test
    @DisplayName("A redirect of the source's own damage stays spent for the damage it redirected")
    void sourceSideRedirectsStaySpent() {
        assertThat(RedirectedDamageRules.staysSpent("SourceKeyedRedirect@a1b2")).isTrue();
        assertThat(RedirectedDamageRules.staysSpent("SourceKeyedRedirect:9e")).isTrue();
        assertThat(RedirectedDamageRules.staysSpent("TurnRedirectToCreature")).isTrue();
    }

    @Test
    @DisplayName("The original recipient's effects don't stay spent for the new recipient")
    void recipientSideEffectsDoNotStaySpent() {
        assertThat(RedirectedDamageRules.staysSpent("RecipientMultiplier")).isFalse();
        assertThat(RedirectedDamageRules.staysSpent("DamageReplacement")).isFalse();
        assertThat(RedirectedDamageRules.staysSpent("SourceRedirectShield")).isFalse();
        assertThat(RedirectedDamageRules.staysSpent("ChosenSourceNextDamageShield:4d")).isFalse();
    }

    @Test
    @DisplayName("Preventions that aren't about one recipient stay spent for the damage they affected")
    void sharedPreventionsStaySpent() {
        assertThat(RedirectedDamageRules.staysSpent("AllButOnePrevention:emblem0#1")).isTrue();
        assertThat(RedirectedDamageRules.staysSpent("AllButOnePrevention:3f1c#1@a1b2")).isTrue();
    }

    @Test
    @DisplayName("A redirection effect that moved the damage stays spent, per instance and source portion")
    void redirectionEffectsStaySpent() {
        assertThat(RedirectedDamageRules.staysSpent("PermanentAbsorbsDamage:3f1c")).isTrue();
        assertThat(RedirectedDamageRules.staysSpent("PermanentAbsorbsDamage:3f1c@a1b2")).isTrue();
        assertThat(RedirectedDamageRules.staysSpent("EnchantedCreatureRedirectToController:3f1c@a1b2")).isTrue();
        assertThat(RedirectedDamageRules.staysSpent("CreatureRedirectShield:3f1c")).isTrue();
    }
}
