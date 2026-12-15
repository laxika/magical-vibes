package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ManaProvenanceTest {

    @Test
    @DisplayName("Provenances with the same traits are equal whatever order the traits were given in")
    void equalRegardlessOfTraitOrder() {
        ManaProvenance first = ManaProvenance.of(ManaSourceTrait.SNOW, ManaSourceTrait.CREATURE);
        ManaProvenance second = ManaProvenance.NONE.with(ManaSourceTrait.CREATURE).with(ManaSourceTrait.SNOW);

        assertThat(first).isEqualTo(second).hasSameHashCodeAs(second);
        assertThat(ManaUnit.of(ManaColor.RED, first)).isEqualTo(ManaUnit.of(ManaColor.RED, second));
    }

    @Test
    @DisplayName("Adds a trait only when its condition holds")
    void withIfAddsOnlyWhenTrue() {
        ManaProvenance provenance = ManaProvenance.NONE
                .withIf(true, ManaSourceTrait.CAVE)
                .withIf(false, ManaSourceTrait.DESERT);

        assertThat(provenance.has(ManaSourceTrait.CAVE)).isTrue();
        assertThat(provenance.has(ManaSourceTrait.DESERT)).isFalse();
    }

    @Test
    @DisplayName("Records nothing until a trait or a watched source is added")
    void noneUntilSomethingIsRecorded() {
        UUID sourceId = UUID.randomUUID();

        assertThat(ManaProvenance.NONE.isNone()).isTrue();
        assertThat(ManaProvenance.of().isNone()).isTrue();
        ManaProvenance watched = ManaProvenance.NONE.withSpellCastTriggerSource(sourceId);
        assertThat(watched.isNone()).isFalse();
        assertThat(watched.spellCastTriggerSourceId()).isEqualTo(sourceId);
        assertThat(watched.with(ManaSourceTrait.ARTIFACT).spellCastTriggerSourceId()).isEqualTo(sourceId);
    }

    @Test
    @DisplayName("A unit keeps its provenance when its color or expiry changes")
    void unitKeepsProvenance() {
        ManaUnit unit = ManaUnit.of(ManaColor.GREEN, ManaProvenance.of(ManaSourceTrait.TREASURE));

        assertThat(unit.withColor(ManaColor.BLUE).has(ManaSourceTrait.TREASURE)).isTrue();
        assertThat(unit.withExpiry(ManaExpiry.END_OF_TURN).has(ManaSourceTrait.TREASURE)).isTrue();
        assertThat(ManaUnit.plain(ManaColor.GREEN).provenance()).isEqualTo(ManaProvenance.NONE);
    }
}
