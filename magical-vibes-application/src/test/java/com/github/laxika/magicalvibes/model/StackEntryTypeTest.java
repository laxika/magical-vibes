package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class StackEntryTypeTest {

    @ParameterizedTest
    @EnumSource(StackEntryType.class)
    @DisplayName("Only a spell of a permanent type is a permanent spell: no instant, no sorcery and no ability")
    void permanentSpells(StackEntryType type) {
        boolean permanentSpell = switch (type) {
            case CREATURE_SPELL, ENCHANTMENT_SPELL, ARTIFACT_SPELL, PLANESWALKER_SPELL, BATTLE_SPELL -> true;
            case INSTANT_SPELL, SORCERY_SPELL, TRIGGERED_ABILITY, ACTIVATED_ABILITY -> false;
        };

        assertThat(type.isPermanentSpell()).isEqualTo(permanentSpell);
    }
}
