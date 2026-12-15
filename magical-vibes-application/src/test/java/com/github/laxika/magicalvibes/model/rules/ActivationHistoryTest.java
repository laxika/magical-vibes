package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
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

    @Test
    @DisplayName("An ability of a card in a graveyard is one activated from a graveyard card, not a permanent's")
    void graveyardCardAbility() {
        ActivatedAbility ability = new ActivatedAbility(false, null, List.of(), "Do nothing.");
        StackEntry fromGraveyard = new StackEntry(StackEntryType.ACTIVATED_ABILITY, new Card(), activator,
                "ability", List.of());
        fromGraveyard.setSourceZone(Zone.GRAVEYARD);
        StackEntry fromBattlefield = new StackEntry(StackEntryType.ACTIVATED_ABILITY, new Card(), other, "ability",
                List.of());
        TurnHistory history = TurnHistory.EMPTY
                .append(new SpellEvent.Activated(activator, fromGraveyard, ability, null, activator, false, 0,
                        false), activator)
                .append(new SpellEvent.Activated(other, fromBattlefield, ability, new Permanent(new Card()), other,
                        false, 0, false), activator);

        assertThat(ActivationHistory.activatedBy(history, activator, ActivationHistory.ofGraveyardCard())).isTrue();
        assertThat(ActivationHistory.activatedBy(history, other, ActivationHistory.ofGraveyardCard())).isFalse();
    }

    private static SpellEvent.Activated activated(UUID playerId, ActivatedAbility ability, boolean artifact) {
        return new SpellEvent.Activated(playerId, null, ability, null, playerId, false, 0, false, 0, artifact);
    }
}
