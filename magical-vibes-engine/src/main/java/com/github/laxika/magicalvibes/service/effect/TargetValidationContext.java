package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ResolutionResults;
import com.github.laxika.magicalvibes.model.Zone;

import java.util.UUID;

/**
 * What a target is validated against. {@code eventValue} is the value of the event a triggered ability triggered on
 * (the stack entry's as the ability resolves), which a target restricted by it is judged against
 * ({@code CardManaValueEqualsEventValuePredicate}); {@code null} for a spell, an activated ability and wherever no
 * event is known. {@code stepResults} are what the steps of the resolution the stack entry reads did, a reflexive
 * ability's those of the resolution that made it (CR 603.12), which a target "exiled this way" is judged against
 * ({@code CardThisWayPredicate}); {@code null} wherever no entry is known. {@code gainLink} is the gain through which
 * the source gained the ability whose targets are judged ({@code null}: one of its own or a spell), so "the chosen
 * color / name / type / player" its target restrictions read is what was chosen for that ability's linked abilities,
 * and nothing for a gained ability whose choice wasn't gained with it (CR 607.5a).
 */
public record TargetValidationContext(
        GameData gameData,
        UUID targetId,
        Zone targetZone,
        Card sourceCard,
        int xValue,
        UUID sourceControllerId,
        Permanent sourcePermanentSnapshot,
        boolean deferCostDerivedXValueChecks,
        UUID sourcePermanentId,
        Integer sourcePowerAtTrigger,
        UUID defendingPlayerId,
        UUID triggeringPermanentId,
        UUID triggeringPlayerId,
        Integer eventValue,
        ResolutionResults stepResults,
        String gainLink
) {
    public TargetValidationContext(GameData gameData, UUID targetId, Zone targetZone, Card sourceCard,
                                   int xValue, UUID sourceControllerId, Permanent sourcePermanentSnapshot,
                                   boolean deferCostDerivedXValueChecks, UUID sourcePermanentId,
                                   Integer sourcePowerAtTrigger, UUID defendingPlayerId,
                                   UUID triggeringPermanentId, UUID triggeringPlayerId, Integer eventValue,
                                   ResolutionResults stepResults) {
        this(gameData, targetId, targetZone, sourceCard, xValue, sourceControllerId, sourcePermanentSnapshot,
                deferCostDerivedXValueChecks, sourcePermanentId, sourcePowerAtTrigger, defendingPlayerId,
                triggeringPermanentId, triggeringPlayerId, eventValue, stepResults, null);
    }

    public TargetValidationContext(GameData gameData, UUID targetId, Zone targetZone, Card sourceCard,
                                   int xValue, UUID sourceControllerId, Permanent sourcePermanentSnapshot,
                                   boolean deferCostDerivedXValueChecks, UUID sourcePermanentId,
                                   Integer sourcePowerAtTrigger, UUID defendingPlayerId,
                                   UUID triggeringPermanentId, UUID triggeringPlayerId, Integer eventValue) {
        this(gameData, targetId, targetZone, sourceCard, xValue, sourceControllerId, sourcePermanentSnapshot,
                deferCostDerivedXValueChecks, sourcePermanentId, sourcePowerAtTrigger, defendingPlayerId,
                triggeringPermanentId, triggeringPlayerId, eventValue, null);
    }

    /** This context with the step results of the resolution the stack entry reads ("exiled this way"). */
    public TargetValidationContext withStepResults(ResolutionResults stepResults) {
        return new TargetValidationContext(gameData, targetId, targetZone, sourceCard, xValue, sourceControllerId,
                sourcePermanentSnapshot, deferCostDerivedXValueChecks, sourcePermanentId, sourcePowerAtTrigger,
                defendingPlayerId, triggeringPermanentId, triggeringPlayerId, eventValue, stepResults, gainLink);
    }

    public TargetValidationContext(GameData gameData, UUID targetId, Zone targetZone, Card sourceCard,
                                   int xValue, UUID sourceControllerId, Permanent sourcePermanentSnapshot,
                                   boolean deferCostDerivedXValueChecks, UUID sourcePermanentId,
                                   Integer sourcePowerAtTrigger, UUID defendingPlayerId,
                                   UUID triggeringPermanentId, UUID triggeringPlayerId) {
        this(gameData, targetId, targetZone, sourceCard, xValue, sourceControllerId, sourcePermanentSnapshot,
                deferCostDerivedXValueChecks, sourcePermanentId, sourcePowerAtTrigger, defendingPlayerId,
                triggeringPermanentId, triggeringPlayerId, null);
    }

    /** This context with the value of the event the triggered ability triggered on. */
    public TargetValidationContext withEventValue(Integer eventValue) {
        return new TargetValidationContext(gameData, targetId, targetZone, sourceCard, xValue, sourceControllerId,
                sourcePermanentSnapshot, deferCostDerivedXValueChecks, sourcePermanentId, sourcePowerAtTrigger,
                defendingPlayerId, triggeringPermanentId, triggeringPlayerId, eventValue, stepResults, gainLink);
    }

    public TargetValidationContext(GameData gameData, UUID targetId, Zone targetZone, Card sourceCard,
                                   int xValue, UUID sourceControllerId, Permanent sourcePermanentSnapshot,
                                   boolean deferCostDerivedXValueChecks, UUID sourcePermanentId,
                                   Integer sourcePowerAtTrigger, UUID defendingPlayerId,
                                   UUID triggeringPermanentId) {
        this(gameData, targetId, targetZone, sourceCard, xValue, sourceControllerId, sourcePermanentSnapshot,
                deferCostDerivedXValueChecks, sourcePermanentId, sourcePowerAtTrigger, defendingPlayerId,
                triggeringPermanentId, (UUID) null);
    }

    /**
     * This context judged for an ability the source gained through {@code gainLink} ({@code null}: one of its own),
     * whose target restrictions read the choices made for that ability's linked abilities (CR 607.5a).
     */
    public TargetValidationContext withGainLink(String gainLink) {
        return new TargetValidationContext(gameData, targetId, targetZone, sourceCard, xValue, sourceControllerId,
                sourcePermanentSnapshot, deferCostDerivedXValueChecks, sourcePermanentId, sourcePowerAtTrigger,
                defendingPlayerId, triggeringPermanentId, triggeringPlayerId, eventValue, stepResults, gainLink);
    }

    /** This context with the player the triggered ability's event was about ("that player controls"). */
    public TargetValidationContext withTriggeringPlayerId(UUID triggeringPlayerId) {
        return new TargetValidationContext(gameData, targetId, targetZone, sourceCard, xValue, sourceControllerId,
                sourcePermanentSnapshot, deferCostDerivedXValueChecks, sourcePermanentId, sourcePowerAtTrigger,
                defendingPlayerId, triggeringPermanentId, triggeringPlayerId, eventValue, stepResults, gainLink);
    }

    public TargetValidationContext(GameData gameData, UUID targetId, Zone targetZone, Card sourceCard) {
        this(gameData, targetId, targetZone, sourceCard, 0, null, null, false, null, null, null, null);
    }

    public TargetValidationContext(GameData gameData, UUID targetId, Zone targetZone, Card sourceCard, int xValue) {
        this(gameData, targetId, targetZone, sourceCard, xValue, null, null, false, null, null, null, null);
    }

    public TargetValidationContext(GameData gameData, UUID targetId, Zone targetZone, Card sourceCard,
                                   int xValue, UUID sourceControllerId, Permanent sourcePermanentSnapshot) {
        this(gameData, targetId, targetZone, sourceCard, xValue, sourceControllerId,
                sourcePermanentSnapshot, false, null, null, null, null);
    }

    public TargetValidationContext(GameData gameData, UUID targetId, Zone targetZone, Card sourceCard,
                                   int xValue, UUID sourceControllerId, Permanent sourcePermanentSnapshot,
                                   boolean deferCostDerivedXValueChecks) {
        this(gameData, targetId, targetZone, sourceCard, xValue, sourceControllerId,
                sourcePermanentSnapshot, deferCostDerivedXValueChecks, null, null, null, null);
    }

    public TargetValidationContext(GameData gameData, UUID targetId, Zone targetZone, Card sourceCard,
                                   int xValue, UUID sourceControllerId, Permanent sourcePermanentSnapshot,
                                   UUID sourcePermanentId, Integer sourcePowerAtTrigger) {
        this(gameData, targetId, targetZone, sourceCard, xValue, sourceControllerId,
                sourcePermanentSnapshot, false, sourcePermanentId, sourcePowerAtTrigger, null, null);
    }

    public TargetValidationContext(GameData gameData, UUID targetId, Zone targetZone, Card sourceCard,
                                   int xValue, UUID sourceControllerId, Permanent sourcePermanentSnapshot,
                                   boolean deferCostDerivedXValueChecks, UUID sourcePermanentId,
                                   Integer sourcePowerAtTrigger) {
        this(gameData, targetId, targetZone, sourceCard, xValue, sourceControllerId,
                sourcePermanentSnapshot, deferCostDerivedXValueChecks, sourcePermanentId,
                sourcePowerAtTrigger, null, null);
    }

    public TargetValidationContext(GameData gameData, UUID targetId, Zone targetZone, Card sourceCard,
                                   int xValue, UUID sourceControllerId, Permanent sourcePermanentSnapshot,
                                   UUID sourcePermanentId, Integer sourcePowerAtTrigger,
                                   UUID defendingPlayerId) {
        this(gameData, targetId, targetZone, sourceCard, xValue, sourceControllerId,
                sourcePermanentSnapshot, false, sourcePermanentId, sourcePowerAtTrigger,
                defendingPlayerId, null);
    }
}

