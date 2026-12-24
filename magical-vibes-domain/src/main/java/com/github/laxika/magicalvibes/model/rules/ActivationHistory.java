package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Zone;

import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * The activated abilities a {@link TurnHistory} records: every activation whose costs were paid, mana abilities
 * included (CR 602.2b, 601.2i). The player who activated an ability is its activator, whoever controls its source.
 * An activation still being paid for is not one yet, so a check made while paying for an ability ("the first
 * activated ability of an artifact you activate each turn") does not see that ability.
 */
public final class ActivationHistory {

    private ActivationHistory() {
    }

    /** The activations, oldest first. */
    public static Stream<SpellEvent.Activated> activations(TurnHistory history) {
        return history.events(SpellEvent.Activated.class);
    }

    /** The activations {@code playerId} made, oldest first. */
    public static Stream<SpellEvent.Activated> activationsBy(TurnHistory history, UUID playerId) {
        if (playerId == null) {
            return Stream.empty();
        }
        return activations(history).filter(activation -> playerId.equals(activation.activatingPlayerId()));
    }

    /** Whether {@code playerId} activated an ability whose activation matches {@code filter}. */
    public static boolean activatedBy(TurnHistory history, UUID playerId, Predicate<SpellEvent.Activated> filter) {
        return activationsBy(history, playerId).anyMatch(filter);
    }

    /** Matches the activations of an ability that matches {@code filter}. */
    public static Predicate<SpellEvent.Activated> ability(Predicate<ActivatedAbility> filter) {
        return activation -> activation.ability() != null && filter.test(activation.ability());
    }

    /** Matches the activations of an ability of the permanent {@code permanentId}, whatever it has become since. */
    public static Predicate<SpellEvent.Activated> ofPermanent(UUID permanentId) {
        return activation -> activation.activatedPermanent() != null
                && activation.activatedPermanent().getId().equals(permanentId);
    }

    /** Matches the activations of an artifact's ability ({@link SpellEvent.Activated#artifactSource}). */
    public static Predicate<SpellEvent.Activated> ofArtifact() {
        return SpellEvent.Activated::artifactSource;
    }

    /**
     * Matches the activations of an ability of a card in a graveyard: no permanent's, and its stack entry's source zone
     * the graveyard.
     */
    public static Predicate<SpellEvent.Activated> ofGraveyardCard() {
        return activation -> activation.activatedPermanent() == null && activation.abilityEntry() != null
                && activation.abilityEntry().getSourceZone() == Zone.GRAVEYARD;
    }

    /**
     * Whether {@code ability} is a loyalty ability, one with a loyalty symbol in its cost (CR 606.2), a player's spark
     * ability not among them.
     */
    public static boolean isLoyaltyAbility(ActivatedAbility ability) {
        return ability.getLoyaltyCost() != null && !ability.isSparkAbility();
    }
}
