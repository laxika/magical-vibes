package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PendingActivationTest {

    private static final UUID PLAYER = UUID.randomUUID();
    private static final ActivationRequest REQUEST =
            ActivationRequest.from(new ActivationSource.OnBattlefield(UUID.randomUUID())).build();

    @Test
    @DisplayName("An activation waiting on no cost asks about Phyrexian mana, unless it asks for a division")
    void phyrexianManaAndDivisionAreDifferentQuestions() {
        assertThat(new PendingActivation(PLAYER, REQUEST, null).asksPhyrexianLife()).isTrue();
        assertThat(new PendingActivation(PLAYER, REQUEST, CostKey.ability(0)).asksPhyrexianLife()).isFalse();

        PendingActivation division = PendingActivation.forDivision(PLAYER, REQUEST);
        assertThat(division.asksDivision()).isTrue();
        assertThat(division.asksPhyrexianLife()).isFalse();
    }

    @Test
    @DisplayName("An activation waiting on a division waits on no cost")
    void divisionHasNoCostKey() {
        assertThatThrownBy(() -> new PendingActivation(PLAYER, REQUEST, CostKey.ability(0), true))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
