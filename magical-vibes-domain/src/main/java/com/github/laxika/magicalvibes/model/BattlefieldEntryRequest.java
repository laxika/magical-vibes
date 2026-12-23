package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.EnterBattlefieldOnDiscardEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Immutable inputs needed while determining how a permanent enters the battlefield. {@code controllerId} is the player
 * it enters under; {@code puttingPlayerId} the one who puts it there (or creates it, CR 111.2), who differs once an
 * effect changes under whose control it enters.
 */
public record BattlefieldEntryRequest(UUID controllerId,
                                      Permanent permanent,
                                      Set<CardType> enterTappedTypes,
                                      List<Permanent> simultaneouslyEntered,
                                      int xValue,
                                      boolean kicked,
                                      List<String> repeatedAdditionalCosts,
                                      int convokeCreatureCount,
                                      EnterBattlefieldOnDiscardEffect discardReplacement,
                                      EnterWithCountersEffect enterWithCounters,
                                      Zone landPlayZone,
                                      StackEntry sourceStackEntry,
                                      Boolean unleashChoice,
                                      Integer riotCounters,
                                      boolean riotHaste,
                                      UUID puttingPlayerId) {

    public BattlefieldEntryRequest(UUID controllerId, Permanent permanent, Set<CardType> enterTappedTypes,
                                   List<Permanent> simultaneouslyEntered, int xValue, boolean kicked,
                                   List<String> repeatedAdditionalCosts, int convokeCreatureCount,
                                   EnterBattlefieldOnDiscardEffect discardReplacement,
                                   EnterWithCountersEffect enterWithCounters, Zone landPlayZone,
                                   StackEntry sourceStackEntry, Boolean unleashChoice) {
        this(controllerId, permanent, enterTappedTypes, simultaneouslyEntered, xValue, kicked,
                repeatedAdditionalCosts, convokeCreatureCount, discardReplacement, enterWithCounters,
                landPlayZone, sourceStackEntry, unleashChoice, null, false, null);
    }

    public BattlefieldEntryRequest(UUID controllerId, Permanent permanent, Set<CardType> enterTappedTypes,
                                   List<Permanent> simultaneouslyEntered, int xValue, boolean kicked,
                                   List<String> repeatedAdditionalCosts, int convokeCreatureCount,
                                   EnterBattlefieldOnDiscardEffect discardReplacement,
                                   EnterWithCountersEffect enterWithCounters, Zone landPlayZone,
                                   StackEntry sourceStackEntry) {
        this(controllerId, permanent, enterTappedTypes, simultaneouslyEntered, xValue, kicked,
                repeatedAdditionalCosts, convokeCreatureCount, discardReplacement, enterWithCounters,
                landPlayZone, sourceStackEntry, null);
    }

    /** Uses the answered prepared object and the other members of its simultaneous entry batch. */
    public BattlefieldEntryRequest withPermanent(Permanent prepared, List<Permanent> enteredTogether) {
        return withBatchState(prepared, enterTappedTypes, enteredTogether);
    }

    /** Captures the battlefield's entry replacements once after all batch choices are complete. */
    public BattlefieldEntryRequest withBatchState(Permanent prepared, Set<CardType> tappedTypes,
                                                   List<Permanent> enteredTogether) {
        return new BattlefieldEntryRequest(controllerId, prepared, tappedTypes, enteredTogether,
                xValue, kicked, repeatedAdditionalCosts, convokeCreatureCount, discardReplacement,
                enterWithCounters, landPlayZone, sourceStackEntry, unleashChoice, riotCounters, riotHaste, puttingPlayerId);
    }

    /** Same entry with the controller it will enter under, after control-changing replacements. */
    public BattlefieldEntryRequest withControllerId(UUID enteringControllerId) {
        return new BattlefieldEntryRequest(enteringControllerId, permanent, enterTappedTypes, simultaneouslyEntered,
                xValue, kicked, repeatedAdditionalCosts, convokeCreatureCount, discardReplacement,
                enterWithCounters, landPlayZone, sourceStackEntry, unleashChoice, riotCounters, riotHaste, puttingPlayerId);
    }

    /** Same entry with {@code value} as the X its enters abilities and replacements read. */
    public BattlefieldEntryRequest withXValue(int value) {
        return new BattlefieldEntryRequest(controllerId, permanent, enterTappedTypes, simultaneouslyEntered,
                value, kicked, repeatedAdditionalCosts, convokeCreatureCount, discardReplacement,
                enterWithCounters, landPlayZone, sourceStackEntry, unleashChoice, riotCounters, riotHaste,
                puttingPlayerId);
    }

    /** Resumes entry after the controller answers the unleash replacement choice. */
    public BattlefieldEntryRequest withUnleashChoice(boolean accepted) {
        return new BattlefieldEntryRequest(controllerId, permanent, enterTappedTypes, simultaneouslyEntered,
                xValue, kicked, repeatedAdditionalCosts, convokeCreatureCount, discardReplacement,
                enterWithCounters, landPlayZone, sourceStackEntry, accepted, riotCounters, riotHaste, puttingPlayerId);
    }

    /** Resumes entry after all separate riot choices have been answered. */
    public BattlefieldEntryRequest withRiotChoices(int counters, boolean haste) {
        return new BattlefieldEntryRequest(controllerId, permanent, enterTappedTypes, simultaneouslyEntered,
                xValue, kicked, repeatedAdditionalCosts, convokeCreatureCount, discardReplacement,
                enterWithCounters, landPlayZone, sourceStackEntry, unleashChoice, counters, haste, puttingPlayerId);
    }

    public BattlefieldEntryRequest(UUID controllerId, Permanent permanent, Set<CardType> enterTappedTypes,
                                   List<Permanent> simultaneouslyEntered, int xValue, boolean kicked,
                                   List<String> repeatedAdditionalCosts, int convokeCreatureCount,
                                   EnterBattlefieldOnDiscardEffect discardReplacement,
                                   EnterWithCountersEffect enterWithCounters, Zone landPlayZone) {
        this(controllerId, permanent, enterTappedTypes, simultaneouslyEntered, xValue, kicked,
                repeatedAdditionalCosts, convokeCreatureCount, discardReplacement, enterWithCounters,
                landPlayZone, null);
    }

    public BattlefieldEntryRequest(UUID controllerId, Permanent permanent, Set<CardType> enterTappedTypes,
                                   List<Permanent> simultaneouslyEntered, int xValue, boolean kicked,
                                   List<String> repeatedAdditionalCosts, int convokeCreatureCount,
                                   EnterBattlefieldOnDiscardEffect discardReplacement,
                                   EnterWithCountersEffect enterWithCounters) {
        this(controllerId, permanent, enterTappedTypes, simultaneouslyEntered, xValue, kicked,
                repeatedAdditionalCosts, convokeCreatureCount, discardReplacement, enterWithCounters, null, null);
    }

    public BattlefieldEntryRequest(UUID controllerId, Permanent permanent, Set<CardType> enterTappedTypes,
                                   List<Permanent> simultaneouslyEntered, int xValue, boolean kicked,
                                   List<String> repeatedAdditionalCosts,
                                   EnterBattlefieldOnDiscardEffect discardReplacement,
                                   EnterWithCountersEffect enterWithCounters) {
        this(controllerId, permanent, enterTappedTypes, simultaneouslyEntered, xValue, kicked,
                repeatedAdditionalCosts, 0, discardReplacement, enterWithCounters, null, null);
    }

    public BattlefieldEntryRequest(UUID controllerId, Permanent permanent, Set<CardType> enterTappedTypes,
                                   List<Permanent> simultaneouslyEntered, int xValue, boolean kicked,
                                   List<String> repeatedAdditionalCosts,
                                   EnterBattlefieldOnDiscardEffect discardReplacement) {
        this(controllerId, permanent, enterTappedTypes, simultaneouslyEntered, xValue, kicked,
                repeatedAdditionalCosts, 0, discardReplacement, null, null, null);
    }

    public BattlefieldEntryRequest(UUID controllerId, Permanent permanent, Set<CardType> enterTappedTypes,
                                   List<Permanent> simultaneouslyEntered, int xValue, boolean kicked,
                                   List<String> repeatedAdditionalCosts) {
        this(controllerId, permanent, enterTappedTypes, simultaneouslyEntered, xValue, kicked,
                repeatedAdditionalCosts, 0, null, null, null, null);
    }

    public BattlefieldEntryRequest {
        puttingPlayerId = puttingPlayerId == null ? controllerId : puttingPlayerId;
        enterTappedTypes = Set.copyOf(enterTappedTypes);
        simultaneouslyEntered = List.copyOf(simultaneouslyEntered);
        repeatedAdditionalCosts = List.copyOf(repeatedAdditionalCosts);
    }

    public BattlefieldEntryRequest deepCopy() {
        return new BattlefieldEntryRequest(controllerId, new Permanent(permanent), enterTappedTypes,
                simultaneouslyEntered.stream().map(Permanent::new).toList(), xValue, kicked,
                repeatedAdditionalCosts, convokeCreatureCount, discardReplacement, enterWithCounters,
                landPlayZone, sourceStackEntry == null ? null : new StackEntry(sourceStackEntry), unleashChoice,
                riotCounters, riotHaste, puttingPlayerId);
    }
}
