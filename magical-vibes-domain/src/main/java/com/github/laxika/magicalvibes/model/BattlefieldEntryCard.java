package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import java.util.UUID;
import java.util.List;

/**
 * One card in a simultaneous battlefield-entry batch, with an optional chosen Aura attachment.
 *
 * @param recordsStep the step of the resolving entry this card's entry is added to as it enters:
 *                    {@link StepKind#RETURN} for a put step (also "returned this resolution"),
 *                    {@link StepKind#CONJURE} for a conjure onto the battlefield (also "created this resolution"),
 *                    {@code null} for none
 * @param returnRiders what the graveyard return putting it there gives it as and after it enters, {@code null} for
 *                     none
 * @param returnedWhenSourceLeftId the permanent whose leaving the battlefield ended the card's exile and returns it
 *                     (CR 610.3), {@code null} for any other entry
 * @param putOntoBattlefieldBy the player whose effect puts it under another player's control
 *                     ({@link Permanent#getPutOntoBattlefieldBy()}), {@code null} for the player it enters under
 */
public record BattlefieldEntryCard(UUID controllerId, UUID zoneOwnerId, Card card, Zone origin,
                                   UUID attachmentId, UUID protectorPlayerId, Permanent preparedPermanent,
                                   List<StackEntry> afterEntryTriggers, boolean tapped,
                                   PutCardsOntoBattlefieldEffect.EnteringAs entering, List<UUID> hosts,
                                   StepKind recordsStep, GraveyardReturnRiders returnRiders,
                                   UUID returnedWhenSourceLeftId, UUID putOntoBattlefieldBy) {
    public BattlefieldEntryCard(UUID controllerId, UUID zoneOwnerId, Card card, Zone origin,
                                UUID attachmentId, UUID protectorPlayerId, Permanent preparedPermanent,
                                List<StackEntry> afterEntryTriggers, boolean tapped,
                                PutCardsOntoBattlefieldEffect.EnteringAs entering, List<UUID> hosts,
                                StepKind recordsStep) {
        this(controllerId, zoneOwnerId, card, origin, attachmentId, protectorPlayerId, preparedPermanent,
                afterEntryTriggers, tapped, entering, hosts, recordsStep, null, null, null);
    }

    public BattlefieldEntryCard(UUID controllerId, UUID zoneOwnerId, Card card, Zone origin,
                                UUID attachmentId, UUID protectorPlayerId, Permanent preparedPermanent,
                                List<StackEntry> afterEntryTriggers, boolean tapped) {
        this(controllerId, zoneOwnerId, card, origin, attachmentId, protectorPlayerId,
                preparedPermanent, afterEntryTriggers, tapped, null, null, null);
    }

    public BattlefieldEntryCard(UUID controllerId, UUID zoneOwnerId, Card card, Zone origin,
                                UUID attachmentId, UUID protectorPlayerId, Permanent preparedPermanent,
                                List<StackEntry> afterEntryTriggers) {
        this(controllerId, zoneOwnerId, card, origin, attachmentId, protectorPlayerId,
                preparedPermanent, afterEntryTriggers, false, null, null, null);
    }
    public BattlefieldEntryCard(UUID controllerId, UUID zoneOwnerId, Card card, Zone origin,
                                UUID attachmentId, UUID protectorPlayerId) {
        this(controllerId, zoneOwnerId, card, origin, attachmentId, protectorPlayerId, null, List.of());
    }

    public BattlefieldEntryCard {
        afterEntryTriggers = List.copyOf(afterEntryTriggers);
    }
    public BattlefieldEntryCard(UUID controllerId, UUID zoneOwnerId, Card card, Zone origin,
                                UUID attachmentId) {
        this(controllerId, zoneOwnerId, card, origin, attachmentId, null);
    }

    public BattlefieldEntryCard withAttachment(UUID id) {
        return new BattlefieldEntryCard(controllerId, zoneOwnerId, card, origin, id, protectorPlayerId,
                preparedPermanent, afterEntryTriggers, tapped, entering, hosts, recordsStep, returnRiders,
                returnedWhenSourceLeftId, putOntoBattlefieldBy);
    }

    public BattlefieldEntryCard withProtector(UUID id) {
        return new BattlefieldEntryCard(controllerId, zoneOwnerId, card, origin, attachmentId, id,
                preparedPermanent, afterEntryTriggers, tapped, entering, hosts, recordsStep, returnRiders,
                returnedWhenSourceLeftId, putOntoBattlefieldBy);
    }

    public BattlefieldEntryCard withPreparedPermanent(Permanent permanent, List<StackEntry> triggers) {
        return new BattlefieldEntryCard(controllerId, zoneOwnerId, card, origin, attachmentId, protectorPlayerId,
                permanent, triggers, tapped, entering, hosts, recordsStep, returnRiders,
                returnedWhenSourceLeftId, putOntoBattlefieldBy);
    }

    public BattlefieldEntryCard withTapped(boolean value) {
        return new BattlefieldEntryCard(controllerId, zoneOwnerId, card, origin, attachmentId, protectorPlayerId,
                preparedPermanent, afterEntryTriggers, value, entering, hosts, recordsStep, returnRiders,
                returnedWhenSourceLeftId, putOntoBattlefieldBy);
    }

    /** This card entering as that says, beyond what the card itself is. */
    public BattlefieldEntryCard withEntering(PutCardsOntoBattlefieldEffect.EnteringAs value) {
        return new BattlefieldEntryCard(controllerId, zoneOwnerId, card, origin, attachmentId, protectorPlayerId,
                preparedPermanent, afterEntryTriggers, tapped, value, hosts, recordsStep, returnRiders,
                returnedWhenSourceLeftId, putOntoBattlefieldBy);
    }

    /** This card, an Aura, entering attached to one of these permanents or players (what the effect names). */
    public BattlefieldEntryCard withHosts(List<UUID> value) {
        return new BattlefieldEntryCard(controllerId, zoneOwnerId, card, origin, attachmentId, protectorPlayerId,
                preparedPermanent, afterEntryTriggers, tapped, entering, List.copyOf(value), recordsStep,
                returnRiders,
                returnedWhenSourceLeftId, putOntoBattlefieldBy);
    }

    /** This card entering as part of a step that records what it put onto the battlefield ({@code StepKind.RETURN}). */
    public BattlefieldEntryCard recordingReturn() {
        return recording(StepKind.RETURN);
    }

    /** This card, just conjured, entering as part of a conjure step ({@code StepKind.CONJURE}). */
    public BattlefieldEntryCard recordingConjure() {
        return recording(StepKind.CONJURE);
    }

    private BattlefieldEntryCard recording(StepKind kind) {
        return new BattlefieldEntryCard(controllerId, zoneOwnerId, card, origin, attachmentId, protectorPlayerId,
                preparedPermanent, afterEntryTriggers, tapped, entering, hosts, kind, returnRiders,
                returnedWhenSourceLeftId, putOntoBattlefieldBy);
    }

    /** This card entering with what a graveyard return gives it ({@link GraveyardReturnRiders}). */
    public BattlefieldEntryCard withReturnRiders(GraveyardReturnRiders value) {
        return new BattlefieldEntryCard(controllerId, zoneOwnerId, card, origin, attachmentId, protectorPlayerId,
                preparedPermanent, afterEntryTriggers, tapped, entering, hosts, recordsStep, value,
                returnedWhenSourceLeftId, putOntoBattlefieldBy);
    }

    /** This card returning from exile because the permanent {@code sourceId} left the battlefield. */
    public BattlefieldEntryCard withReturnedWhenSourceLeft(UUID sourceId) {
        return new BattlefieldEntryCard(controllerId, zoneOwnerId, card, origin, attachmentId, protectorPlayerId,
                preparedPermanent, afterEntryTriggers, tapped, entering, hosts, recordsStep, returnRiders, sourceId,
                putOntoBattlefieldBy);
    }

    /** This card put onto the battlefield by {@code playerId}, whoever it enters under. */
    public BattlefieldEntryCard putBy(UUID playerId) {
        return new BattlefieldEntryCard(controllerId, zoneOwnerId, card, origin, attachmentId, protectorPlayerId,
                preparedPermanent, afterEntryTriggers, tapped, entering, hosts, recordsStep, returnRiders,
                returnedWhenSourceLeftId, playerId);
    }

    public Card enteringCard() {
        return preparedPermanent == null ? card : preparedPermanent.getCard();
    }

    public BattlefieldEntryCard deepCopy() {
        return new BattlefieldEntryCard(controllerId, zoneOwnerId, card, origin, attachmentId, protectorPlayerId,
                preparedPermanent == null ? null : new Permanent(preparedPermanent),
                afterEntryTriggers.stream().map(StackEntry::new).toList(), tapped, entering, hosts, recordsStep,
                returnRiders,
                returnedWhenSourceLeftId, putOntoBattlefieldBy);
    }
}
