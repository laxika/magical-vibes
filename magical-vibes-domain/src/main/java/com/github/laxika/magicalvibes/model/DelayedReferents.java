package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.rules.DepartedAttachments;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What a delayed triggered ability a resolving spell or ability made refers to besides the permanent and player
 * {@link TemporaryGlobalTriggeredAbility} records ("those creatures", "that card", "the exiled cards"), and the turn it
 * waits past. The ability still affects an object it refers to that changed characteristics, and doesn't affect one
 * that left the zone it was expected in (CR 603.7c); its stack entry records them as it triggers, whatever its
 * effects are.
 *
 * @param permanentIds     the permanents it is about, recorded as its entry's declared objects
 * @param cardIds          the cards it is about, recorded as its entry's target cards; a lone one is also its
 *                         triggering card
 * @param cardEntryVersions the graveyard stay each of its cards was in as it was made, by card id, recorded with the
 *                         triggering cards so the ability doesn't affect a card that left that graveyard and came back
 *                         (CR 400.7); several for "that card" of a melded or merged permanent, which became several
 *                         cards (CR 713.8c, 731.3c); empty for cards in no recorded stay
 * @param afterTurn        the turn it waits past: "at the beginning of the next turn's upkeep" made during turn N can
 *                         trigger only in a later turn; {@code -1} for none
 * @param extraTurnSequence the extra turn it is about ("at the beginning of that turn's end step" after "take an extra
 *                         turn after this one", {@code GameData.currentExtraTurnSequence}): it can trigger only in
 *                         that turn; {@code -1} for none
 * @param permanentAttachments the Auras and Equipment attached to its first permanent just before that permanent left
 *                         the battlefield (CR 608.2h), recorded by its departure and kept in its entry for "destroy
 *                         all Equipment attached to that creature" (Corrosive Ooze); {@link DepartedAttachments#NONE}
 *                         while it is still there
 * @param triggeringPermanentId the permanent its entry records as its triggering permanent when that isn't the
 *                         permanent it is about ("destroy the other creature at end of combat. ... put a +1/+1 counter
 *                         on the first creature", Infinite Authority), or than the one its event is about ("when this
 *                         artifact leaves the battlefield this turn, destroy that creature", War Barge); {@code null}
 *                         when it is the permanent it is about
 * @param combatPhase      the combat phase of the turn it is about ("at the beginning of that combat" after "there
 *                         is an additional combat phase", CR 500.8), counted as {@code GameData.combatPhasesThisTurn}
 *                         is as that phase begins: it can trigger only at that one; {@code -1} for none
 * @param stepResults      what the step it was made after did ("exile those tokens", "return those cards"), each
 *                         card bound to its stay ({@link MovedCard#entryVersion}); its stack entry reads them as that
 *                         step's outcome ({@link ResolutionResults#EMPTY} for none)
 * @param madeByResolution the resolution that made it ({@code GameData.resolutionOrdinal}), for an engine-built delayed
 *                         ability that more permanents the same resolution schedules for the same step join, as it is
 *                         one delayed triggered ability (CR 603.7a), while another resolution makes another; {@code 0}
 *                         for none
 * @param sourceTransformations how often the permanent that is its source had transformed or converted as it was
 *                         created ({@link Permanent#getTransformationSequence()}): an instruction of it to transform
 *                         that permanent is ignored once it has done so since (CR 701.27g); {@code null} for an
 *                         ability that transforms nothing or has no permanent as its source
 */
public record DelayedReferents(List<UUID> permanentIds, List<UUID> cardIds, Map<UUID, Long> cardEntryVersions, int afterTurn,
                               long extraTurnSequence, DepartedAttachments permanentAttachments,
                               UUID triggeringPermanentId, int combatPhase, ResolutionResults stepResults,
                               long madeByResolution, Integer sourceTransformations) {

    /** No objects and no turn to wait past. */
    public static final DelayedReferents NONE = new DelayedReferents(List.of(), List.of(), Map.of(), -1, -1,
            DepartedAttachments.NONE, null, -1, ResolutionResults.EMPTY);

    public DelayedReferents {
        permanentIds = List.copyOf(permanentIds);
        cardIds = List.copyOf(cardIds);
        cardEntryVersions = Map.copyOf(cardEntryVersions);
        stepResults = stepResults == null ? ResolutionResults.EMPTY : stepResults;
        permanentAttachments = permanentAttachments == null ? DepartedAttachments.NONE : permanentAttachments;
    }

    /** These referents, made by no resolution in particular. */
    public DelayedReferents(List<UUID> permanentIds, List<UUID> cardIds, Map<UUID, Long> cardEntryVersions, int afterTurn,
                            long extraTurnSequence, DepartedAttachments permanentAttachments,
                            UUID triggeringPermanentId, int combatPhase, ResolutionResults stepResults) {
        this(permanentIds, cardIds, cardEntryVersions, afterTurn, extraTurnSequence, permanentAttachments,
                triggeringPermanentId, combatPhase, stepResults, 0, null);
    }

    /** About the permanents {@code permanentIds}. */
    public static DelayedReferents permanents(List<UUID> permanentIds) {
        return new DelayedReferents(permanentIds, List.of(), Map.of(), -1, -1, DepartedAttachments.NONE, null, -1, ResolutionResults.EMPTY);
    }

    /** About the cards {@code cardIds}. */
    public static DelayedReferents cards(List<UUID> cardIds) {
        return new DelayedReferents(List.of(), cardIds, Map.of(), -1, -1, DepartedAttachments.NONE, null, -1, ResolutionResults.EMPTY);
    }

    /** About the card {@code cardId} in the graveyard stay {@code entryVersion}. */
    public static DelayedReferents graveyardCard(UUID cardId, long entryVersion) {
        return new DelayedReferents(List.of(), List.of(cardId),
                entryVersion < 0 ? Map.of() : Map.of(cardId, entryVersion), -1, -1, DepartedAttachments.NONE, null, -1,
                ResolutionResults.EMPTY);
    }

    /** About the cards {@code cardIds}, each in the graveyard stay it is in now. */
    public static DelayedReferents graveyardCards(GameData gameData, List<UUID> cardIds) {
        Map<UUID, Long> stays = new LinkedHashMap<>();
        cardIds.forEach(cardId -> stays.put(cardId, gameData.graveyardEntryVersion(cardId)));
        return graveyardCards(stays);
    }

    /** About the cards {@code stays} names, in its order, each in the graveyard stay it gives. */
    public static DelayedReferents graveyardCards(Map<UUID, Long> stays) {
        return new DelayedReferents(List.of(), List.copyOf(stays.keySet()), stays, -1, -1,
                DepartedAttachments.NONE, null, -1, ResolutionResults.EMPTY);
    }

    /** These referents, waiting past the turn {@code turnNumber}. */
    public DelayedReferents afterTurn(int turnNumber) {
        return new DelayedReferents(permanentIds, cardIds, cardEntryVersions, turnNumber, extraTurnSequence,
                permanentAttachments, triggeringPermanentId, combatPhase, stepResults, madeByResolution,
                sourceTransformations);
    }

    /** These referents, about the extra turn {@code sequence} alone ("that turn's end step"). */
    public DelayedReferents duringExtraTurn(long sequence) {
        return new DelayedReferents(permanentIds, cardIds, cardEntryVersions, afterTurn, sequence,
                permanentAttachments, triggeringPermanentId, combatPhase, stepResults, madeByResolution,
                sourceTransformations);
    }

    /** These referents about the permanents {@code newPermanentIds} instead. */
    public DelayedReferents withPermanentIds(List<UUID> newPermanentIds) {
        return new DelayedReferents(newPermanentIds, cardIds, cardEntryVersions, afterTurn, extraTurnSequence,
                permanentAttachments, triggeringPermanentId, combatPhase, stepResults, madeByResolution,
                sourceTransformations);
    }

    /** These referents with {@code attachments} as what was attached to the first permanent as it left. */
    public DelayedReferents withPermanentAttachments(DepartedAttachments attachments) {
        return new DelayedReferents(permanentIds, cardIds, cardEntryVersions, afterTurn, extraTurnSequence,
                attachments, triggeringPermanentId, combatPhase, stepResults, madeByResolution,
                sourceTransformations);
    }

    /** These referents with the permanent {@code permanentId} as the one their entry records as triggering. */
    public DelayedReferents withTriggeringPermanent(UUID permanentId) {
        return new DelayedReferents(permanentIds, cardIds, cardEntryVersions, afterTurn, extraTurnSequence,
                permanentAttachments, permanentId, combatPhase, stepResults, madeByResolution,
                sourceTransformations);
    }

    /** These referents, about the combat phase {@code phase} of the turn alone ("at the beginning of that combat"). */
    public DelayedReferents duringCombatPhase(int phase) {
        return new DelayedReferents(permanentIds, cardIds, cardEntryVersions, afterTurn, extraTurnSequence,
                permanentAttachments, triggeringPermanentId, phase, stepResults, madeByResolution,
                sourceTransformations);
    }

    /** These referents, with {@code results} as what the step the ability was made after did. */
    public DelayedReferents withStepResults(ResolutionResults results) {
        return new DelayedReferents(permanentIds, cardIds, cardEntryVersions, afterTurn, extraTurnSequence,
                permanentAttachments, triggeringPermanentId, combatPhase, results, madeByResolution,
                sourceTransformations);
    }

    /** These referents, made by the resolution {@code resolution}. */
    public DelayedReferents madeBy(long resolution) {
        return new DelayedReferents(permanentIds, cardIds, cardEntryVersions, afterTurn, extraTurnSequence,
                permanentAttachments, triggeringPermanentId, combatPhase, stepResults, resolution,
                sourceTransformations);
    }

    /**
     * These referents of an ability made now whose source is the permanent {@code sourcePermanentId}, or none: with how
     * often that permanent has transformed so far ({@link GameData#transformationsOf}).
     */
    public DelayedReferents madeNowBy(GameData gameData, UUID sourcePermanentId) {
        return new DelayedReferents(permanentIds, cardIds, cardEntryVersions, afterTurn, extraTurnSequence,
                permanentAttachments, triggeringPermanentId, combatPhase, stepResults, madeByResolution,
                gameData.transformationsOf(sourcePermanentId));
    }
}
