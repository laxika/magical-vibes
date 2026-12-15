package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ActivationHistoryTest {

    private final UUID activator = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    @Test
    @DisplayName("An activation is credited to the player who activated it, filtered by its ability")
    void activationsByAbility() {
        ActivatedAbility loyalty = new ActivatedAbility(1, List.of(), "+1: Do nothing.");
        ActivatedAbility tap = new ActivatedAbility(true, null, List.of(), "{T}: Do nothing.");
        TurnHistory history = TurnHistory.EMPTY
                .append(activated(activator, loyalty, false), activator)
                .append(activated(other, tap, false), activator);

        assertThat(ActivationHistory.activatedBy(history, activator,
                ActivationHistory.ability(ActivationHistory::isLoyaltyAbility))).isTrue();
        assertThat(ActivationHistory.activatedBy(history, other,
                ActivationHistory.ability(ActivationHistory::isLoyaltyAbility))).isFalse();
        assertThat(ActivationHistory.activatedBy(history, other, activation -> true)).isTrue();
        assertThat(ActivationHistory.activatedBy(history, null, activation -> true)).isFalse();
    }

    @Test
    @DisplayName("A spark ability is not a loyalty ability")
    void sparkIsNotLoyalty() {
        ActivatedAbility spark = new ActivatedAbility(1, List.of(), "+1: Do nothing.").withSpark();

        assertThat(ActivationHistory.isLoyaltyAbility(spark)).isFalse();
        assertThat(ActivationHistory.isLoyaltyAbility(new ActivatedAbility(-1, List.of(), "-1: Do nothing.")))
                .isTrue();
    }

    @Test
    @DisplayName("An artifact's ability is one whose activation records an artifact source")
    void artifactAbility() {
        ActivatedAbility tap = new ActivatedAbility(true, null, List.of(), "{T}: Do nothing.");
        TurnHistory history = TurnHistory.EMPTY
                .append(activated(other, tap, false), activator)
                .append(activated(activator, tap, true), activator);

        assertThat(ActivationHistory.activatedBy(history, activator, ActivationHistory.ofArtifact())).isTrue();
        assertThat(ActivationHistory.activatedBy(history, other, ActivationHistory.ofArtifact())).isFalse();
    }

    private static SpellEvent.Activated activated(UUID playerId, ActivatedAbility ability, boolean artifact) {
        return new SpellEvent.Activated(playerId, null, ability, null, playerId, false, 0, false, 0, artifact);
    }
}
