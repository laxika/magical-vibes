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
        assertThat(RedirectedDamageRules.staysSpent("SourceRedirect:9e#1@a1b2")).isTrue();
        assertThat(RedirectedDamageRules.staysSpent("SourceRedirect:9e#1")).isTrue();
        assertThat(RedirectedDamageRules.staysSpent("Redirect:3f1c#1")).isTrue();
    }

    @Test
    @DisplayName("The original recipient's effects don't stay spent for the new recipient")
    void recipientSideEffectsDoNotStaySpent() {
        assertThat(RedirectedDamageRules.staysSpent("RecipientMultiplier")).isFalse();
        assertThat(RedirectedDamageRules.staysSpent("DamageReplacement")).isFalse();
    }

    @Test
    @DisplayName("Preventions that aren't about one recipient stay spent for the damage they affected")
    void sharedPreventionsStaySpent() {
        assertThat(RedirectedDamageRules.staysSpent("PartialPrevention:emblem0#1")).isTrue();
        assertThat(RedirectedDamageRules.staysSpent("PartialPrevention:3f1c#1@a1b2")).isTrue();
        assertThat(RedirectedDamageRules.staysSpent("ChosenSourceUsedUpPrevention:4d")).isTrue();
    }

    @Test
    @DisplayName("A redirection effect that moved the damage stays spent, per instance and source portion")
    void redirectionEffectsStaySpent() {
        assertThat(RedirectedDamageRules.staysSpent("PermanentAbsorbsDamage:3f1c")).isTrue();
        assertThat(RedirectedDamageRules.staysSpent("PermanentAbsorbsDamage:3f1c@a1b2")).isTrue();
        assertThat(RedirectedDamageRules.staysSpent("EnchantedCreatureRedirectToController:3f1c@a1b2")).isTrue();
    }
}
