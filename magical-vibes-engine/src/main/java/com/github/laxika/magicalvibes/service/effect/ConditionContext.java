package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ResolutionResults;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import lombok.With;

import java.util.List;
import java.util.UUID;

/**
 * Evaluation context for a {@link com.github.laxika.magicalvibes.model.condition.Condition}.
 * Carries source-of-truth values shared by stack, trigger, entry, and static evaluations.
 * {@code sourcePermanentId} is, for a delayed triggered ability, the source permanent of the ability that created it (CR
 * 603.7e).
 * {@code attackedTargetId} is the player, planeswalker or battle an attack trigger's event was aimed at, where it isn't
 * the {@code targetId} ({@link #withAttackedTargetId}). {@code sourceGraveyardEntryVersion} is the graveyard incarnation the
 * source card had as an ability of it triggered from a graveyard, or {@code -1}
 * ({@link #withSourceGraveyardEntryVersion}). {@code casualtyCostPaid} says whether a casualty cost was paid for the spell,
 * or for the spell whose cast trigger the entry is ({@link #forStackEntry}). {@code triggeringSpell} is the spell a cast trigger
 * was about, as it was on the stack ({@link #withTriggeringSpell}; the entry's triggering spell as it resolves), whose
 * recorded mana spent the mana-spent conditions read. {@code sacrificedPermanent} is the permanent sacrificed to cast or
 * activate the entry, or by its resolution, as it last existed on the battlefield (CR 608.2h). {@code resolvingEntry} is the
 * stack entry the condition is judged for ({@link #forStackEntry}), through which a condition naming a permanent or
 * player subject ({@code PermanentMatches}, {@code PlayerMatches}) resolves it as the entry's effects would; {@code null}
 * where there is none. {@code gainLink} is the gain the judged ability came through ({@code null}: one of its source's
 * own), so a condition reading "the chosen player / mode / number" reads what was chosen for that ability's linked
 * abilities, and nothing for a gained ability whose choice wasn't gained with it (CR 607.5a): the entry's as it resolves
 * ({@link #forStackEntry}), the triggered ability's as it triggers ({@link #withGainLink}).
 * {@code treasureManaSpentToActivate} is how much mana from Treasures was spent to activate the entry's ability or, as an
 * ability triggers on an activation, on that activation.
 */
@With
public record ConditionContext(
        UUID controllerId,
        UUID sourcePermanentId,
        Permanent sourcePermanent,
        Card sourceCard,
        boolean kicked,
        boolean buyback,
        boolean prowl,
        boolean madness,
        boolean castForForetell,
        boolean overloaded,
        Zone sourceZone,
        int xValue,
        UUID targetId,
        Card triggeringCard,
        boolean staticEvaluation,
        boolean putCounterCostPaid,
        boolean beholdCostPaid,
        UUID triggeringPermanentId,
        Integer triggeringPermanentPowerAtTrigger,
        Card sacrificedCard,
        List<String> repeatedAdditionalCosts,
        boolean alternateCost,
        boolean spectacle,
        boolean controlledMountAsCast,
        boolean controlledFaerieAsCast,
        boolean collectEvidenceCostPaid,
        boolean castDuringMainPhase,
        int eventValue,
        boolean waterbendCostPaid,
        boolean giftPromised,
        boolean revealCardFromHandCostPaid,
        boolean controlledDragonAsCast
, int treasureManaSpentToActivate, boolean teamworkCostPaid, boolean controlledModifiedCreatureAsCast, boolean copiedSpell,
        UUID attackedTargetId,
        ResolutionResults resolutionResults,
        long sourceGraveyardEntryVersion,
        boolean casualtyCostPaid,
        StackEntry triggeringSpell,
        Permanent sacrificedPermanent,
        StackEntry resolvingEntry,
        String gainLink) {

    /** A context judged for {@code resolvingEntry}'s ability ({@code null}: for none, as a source's own). */
    public ConditionContext(
        UUID controllerId,
        UUID sourcePermanentId,
        Permanent sourcePermanent,
        Card sourceCard,
        boolean kicked,
        boolean buyback,
        boolean prowl,
        boolean madness,
        boolean castForForetell,
        boolean overloaded,
        Zone sourceZone,
        int xValue,
        UUID targetId,
        Card triggeringCard,
        boolean staticEvaluation,
        boolean putCounterCostPaid,
        boolean beholdCostPaid,
        UUID triggeringPermanentId,
        Integer triggeringPermanentPowerAtTrigger,
        Card sacrificedCard,
        List<String> repeatedAdditionalCosts,
        boolean alternateCost,
        boolean spectacle,
        boolean controlledMountAsCast,
        boolean controlledFaerieAsCast,
        boolean collectEvidenceCostPaid,
        boolean castDuringMainPhase,
        int eventValue,
        boolean waterbendCostPaid,
        boolean giftPromised,
        boolean revealCardFromHandCostPaid,
        boolean controlledDragonAsCast
, int treasureManaSpentToActivate, boolean teamworkCostPaid, boolean controlledModifiedCreatureAsCast, boolean copiedSpell,
        UUID attackedTargetId,
        ResolutionResults resolutionResults,
        long sourceGraveyardEntryVersion,
        boolean casualtyCostPaid,
        StackEntry triggeringSpell,
        Permanent sacrificedPermanent,
        StackEntry resolvingEntry) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl, madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard, staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId, triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts, alternateCost, spectacle, controlledMountAsCast, controlledFaerieAsCast, collectEvidenceCostPaid, castDuringMainPhase, eventValue, waterbendCostPaid, giftPromised, revealCardFromHandCostPaid, controlledDragonAsCast, treasureManaSpentToActivate, teamworkCostPaid, controlledModifiedCreatureAsCast, copiedSpell, attackedTargetId, resolutionResults, sourceGraveyardEntryVersion, casualtyCostPaid, triggeringSpell, sacrificedPermanent, resolvingEntry,
                resolvingEntry == null ? null : resolvingEntry.getGainLink());
    }

    /** A context judged for no stack entry ({@link #forStackEntry} records the entry it is built from). */
    public ConditionContext(
        UUID controllerId,
        UUID sourcePermanentId,
        Permanent sourcePermanent,
        Card sourceCard,
        boolean kicked,
        boolean buyback,
        boolean prowl,
        boolean madness,
        boolean castForForetell,
        boolean overloaded,
        Zone sourceZone,
        int xValue,
        UUID targetId,
        Card triggeringCard,
        boolean staticEvaluation,
        boolean putCounterCostPaid,
        boolean beholdCostPaid,
        UUID triggeringPermanentId,
        Integer triggeringPermanentPowerAtTrigger,
        Card sacrificedCard,
        List<String> repeatedAdditionalCosts,
        boolean alternateCost,
        boolean spectacle,
        boolean controlledMountAsCast,
        boolean controlledFaerieAsCast,
        boolean collectEvidenceCostPaid,
        boolean castDuringMainPhase,
        int eventValue,
        boolean waterbendCostPaid,
        boolean giftPromised,
        boolean revealCardFromHandCostPaid,
        boolean controlledDragonAsCast
, int treasureManaSpentToActivate, boolean teamworkCostPaid, boolean controlledModifiedCreatureAsCast, boolean copiedSpell,
        UUID attackedTargetId,
        ResolutionResults resolutionResults,
        long sourceGraveyardEntryVersion,
        boolean casualtyCostPaid,
        StackEntry triggeringSpell,
        Permanent sacrificedPermanent) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl, madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard, staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId, triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts, alternateCost, spectacle, controlledMountAsCast, controlledFaerieAsCast, collectEvidenceCostPaid, castDuringMainPhase, eventValue, waterbendCostPaid, giftPromised, revealCardFromHandCostPaid, controlledDragonAsCast, treasureManaSpentToActivate, teamworkCostPaid, controlledModifiedCreatureAsCast, copiedSpell, attackedTargetId, resolutionResults, sourceGraveyardEntryVersion, casualtyCostPaid, triggeringSpell, sacrificedPermanent, null);
    }

    /**
     * A context recording no sacrificed permanent ({@link #forStackEntry} reads the entry's snapshot of the permanent
     * sacrificed to cast or activate it, or by its resolution).
     */
    public ConditionContext(
        UUID controllerId,
        UUID sourcePermanentId,
        Permanent sourcePermanent,
        Card sourceCard,
        boolean kicked,
        boolean buyback,
        boolean prowl,
        boolean madness,
        boolean castForForetell,
        boolean overloaded,
        Zone sourceZone,
        int xValue,
        UUID targetId,
        Card triggeringCard,
        boolean staticEvaluation,
        boolean putCounterCostPaid,
        boolean beholdCostPaid,
        UUID triggeringPermanentId,
        Integer triggeringPermanentPowerAtTrigger,
        Card sacrificedCard,
        List<String> repeatedAdditionalCosts,
        boolean alternateCost,
        boolean spectacle,
        boolean controlledMountAsCast,
        boolean controlledFaerieAsCast,
        boolean collectEvidenceCostPaid,
        boolean castDuringMainPhase,
        int eventValue,
        boolean waterbendCostPaid,
        boolean giftPromised,
        boolean revealCardFromHandCostPaid,
        boolean controlledDragonAsCast
, int treasureManaSpentToActivate, boolean teamworkCostPaid, boolean controlledModifiedCreatureAsCast, boolean copiedSpell,
        UUID attackedTargetId,
        ResolutionResults resolutionResults,
        long sourceGraveyardEntryVersion,
        boolean casualtyCostPaid,
        StackEntry triggeringSpell) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl, madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard, staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId, triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts, alternateCost, spectacle, controlledMountAsCast, controlledFaerieAsCast, collectEvidenceCostPaid, castDuringMainPhase, eventValue, waterbendCostPaid, giftPromised, revealCardFromHandCostPaid, controlledDragonAsCast, treasureManaSpentToActivate, teamworkCostPaid, controlledModifiedCreatureAsCast, copiedSpell, attackedTargetId, resolutionResults, sourceGraveyardEntryVersion, casualtyCostPaid, triggeringSpell, null);
    }

    /**
     * A context recording no triggering spell ({@link #forStackEntry} reads it from the entry, the cast collector sets it
     * with {@link #withTriggeringSpell}).
     */
    public ConditionContext(
        UUID controllerId,
        UUID sourcePermanentId,
        Permanent sourcePermanent,
        Card sourceCard,
        boolean kicked,
        boolean buyback,
        boolean prowl,
        boolean madness,
        boolean castForForetell,
        boolean overloaded,
        Zone sourceZone,
        int xValue,
        UUID targetId,
        Card triggeringCard,
        boolean staticEvaluation,
        boolean putCounterCostPaid,
        boolean beholdCostPaid,
        UUID triggeringPermanentId,
        Integer triggeringPermanentPowerAtTrigger,
        Card sacrificedCard,
        List<String> repeatedAdditionalCosts,
        boolean alternateCost,
        boolean spectacle,
        boolean controlledMountAsCast,
        boolean controlledFaerieAsCast,
        boolean collectEvidenceCostPaid,
        boolean castDuringMainPhase,
        int eventValue,
        boolean waterbendCostPaid,
        boolean giftPromised,
        boolean revealCardFromHandCostPaid,
        boolean controlledDragonAsCast
, int treasureManaSpentToActivate, boolean teamworkCostPaid, boolean controlledModifiedCreatureAsCast, boolean copiedSpell,
        UUID attackedTargetId,
        ResolutionResults resolutionResults,
        long sourceGraveyardEntryVersion,
        boolean casualtyCostPaid) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl, madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard, staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId, triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts, alternateCost, spectacle, controlledMountAsCast, controlledFaerieAsCast, collectEvidenceCostPaid, castDuringMainPhase, eventValue, waterbendCostPaid, giftPromised, revealCardFromHandCostPaid, controlledDragonAsCast, treasureManaSpentToActivate, teamworkCostPaid, controlledModifiedCreatureAsCast, copiedSpell, attackedTargetId, resolutionResults, sourceGraveyardEntryVersion, casualtyCostPaid, null);
    }

    /** A context recording no casualty payment ({@link #forStackEntry} reads it from the entry). */
    public ConditionContext(
        UUID controllerId,
        UUID sourcePermanentId,
        Permanent sourcePermanent,
        Card sourceCard,
        boolean kicked,
        boolean buyback,
        boolean prowl,
        boolean madness,
        boolean castForForetell,
        boolean overloaded,
        Zone sourceZone,
        int xValue,
        UUID targetId,
        Card triggeringCard,
        boolean staticEvaluation,
        boolean putCounterCostPaid,
        boolean beholdCostPaid,
        UUID triggeringPermanentId,
        Integer triggeringPermanentPowerAtTrigger,
        Card sacrificedCard,
        List<String> repeatedAdditionalCosts,
        boolean alternateCost,
        boolean spectacle,
        boolean controlledMountAsCast,
        boolean controlledFaerieAsCast,
        boolean collectEvidenceCostPaid,
        boolean castDuringMainPhase,
        int eventValue,
        boolean waterbendCostPaid,
        boolean giftPromised,
        boolean revealCardFromHandCostPaid,
        boolean controlledDragonAsCast
, int treasureManaSpentToActivate, boolean teamworkCostPaid, boolean controlledModifiedCreatureAsCast, boolean copiedSpell,
        UUID attackedTargetId,
        ResolutionResults resolutionResults,
        long sourceGraveyardEntryVersion) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl, madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard, staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId, triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts, alternateCost, spectacle, controlledMountAsCast, controlledFaerieAsCast, collectEvidenceCostPaid, castDuringMainPhase, eventValue, waterbendCostPaid, giftPromised, revealCardFromHandCostPaid, controlledDragonAsCast, treasureManaSpentToActivate, teamworkCostPaid, controlledModifiedCreatureAsCast, copiedSpell, attackedTargetId, resolutionResults, sourceGraveyardEntryVersion, false);
    }

    /** A context recording no graveyard incarnation of its source ({@link #withSourceGraveyardEntryVersion}). */
    public ConditionContext(
        UUID controllerId,
        UUID sourcePermanentId,
        Permanent sourcePermanent,
        Card sourceCard,
        boolean kicked,
        boolean buyback,
        boolean prowl,
        boolean madness,
        boolean castForForetell,
        boolean overloaded,
        Zone sourceZone,
        int xValue,
        UUID targetId,
        Card triggeringCard,
        boolean staticEvaluation,
        boolean putCounterCostPaid,
        boolean beholdCostPaid,
        UUID triggeringPermanentId,
        Integer triggeringPermanentPowerAtTrigger,
        Card sacrificedCard,
        List<String> repeatedAdditionalCosts,
        boolean alternateCost,
        boolean spectacle,
        boolean controlledMountAsCast,
        boolean controlledFaerieAsCast,
        boolean collectEvidenceCostPaid,
        boolean castDuringMainPhase,
        int eventValue,
        boolean waterbendCostPaid,
        boolean giftPromised,
        boolean revealCardFromHandCostPaid,
        boolean controlledDragonAsCast
, int treasureManaSpentToActivate, boolean teamworkCostPaid, boolean controlledModifiedCreatureAsCast, boolean copiedSpell,
        UUID attackedTargetId,
        ResolutionResults resolutionResults) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl, madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard, staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId, triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts, alternateCost, spectacle, controlledMountAsCast, controlledFaerieAsCast, collectEvidenceCostPaid, castDuringMainPhase, eventValue, waterbendCostPaid, giftPromised, revealCardFromHandCostPaid, controlledDragonAsCast, treasureManaSpentToActivate, teamworkCostPaid, controlledModifiedCreatureAsCast, copiedSpell, attackedTargetId, resolutionResults, -1L);
    }

    /** A context with an empty resolution scratchpad, for evaluations outside a resolving stack entry. */
    public ConditionContext(
        UUID controllerId,
        UUID sourcePermanentId,
        Permanent sourcePermanent,
        Card sourceCard,
        boolean kicked,
        boolean buyback,
        boolean prowl,
        boolean madness,
        boolean castForForetell,
        boolean overloaded,
        Zone sourceZone,
        int xValue,
        UUID targetId,
        Card triggeringCard,
        boolean staticEvaluation,
        boolean putCounterCostPaid,
        boolean beholdCostPaid,
        UUID triggeringPermanentId,
        Integer triggeringPermanentPowerAtTrigger,
        Card sacrificedCard,
        List<String> repeatedAdditionalCosts,
        boolean alternateCost,
        boolean spectacle,
        boolean controlledMountAsCast,
        boolean controlledFaerieAsCast,
        boolean collectEvidenceCostPaid,
        boolean castDuringMainPhase,
        int eventValue,
        boolean waterbendCostPaid,
        boolean giftPromised,
        boolean revealCardFromHandCostPaid,
        boolean controlledDragonAsCast
, int treasureManaSpentToActivate, boolean teamworkCostPaid, boolean controlledModifiedCreatureAsCast, boolean copiedSpell) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl, madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard, staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId, triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts, alternateCost, spectacle, controlledMountAsCast, controlledFaerieAsCast, collectEvidenceCostPaid, castDuringMainPhase, eventValue, waterbendCostPaid, giftPromised, revealCardFromHandCostPaid, controlledDragonAsCast, treasureManaSpentToActivate, teamworkCostPaid, controlledModifiedCreatureAsCast, copiedSpell, null, ResolutionResults.EMPTY);
    }

    public ConditionContext(
        UUID controllerId,
        UUID sourcePermanentId,
        Permanent sourcePermanent,
        Card sourceCard,
        boolean kicked,
        boolean buyback,
        boolean prowl,
        boolean madness,
        boolean castForForetell,
        boolean overloaded,
        Zone sourceZone,
        int xValue,
        UUID targetId,
        Card triggeringCard,
        boolean staticEvaluation,
        boolean putCounterCostPaid,
        boolean beholdCostPaid,
        UUID triggeringPermanentId,
        Integer triggeringPermanentPowerAtTrigger,
        Card sacrificedCard,
        List<String> repeatedAdditionalCosts,
        boolean alternateCost,
        boolean spectacle,
        boolean controlledMountAsCast,
        boolean controlledFaerieAsCast,
        boolean collectEvidenceCostPaid,
        boolean castDuringMainPhase,
        int eventValue,
        boolean waterbendCostPaid,
        boolean giftPromised,
        boolean revealCardFromHandCostPaid,
        boolean controlledDragonAsCast
, int treasureManaSpentToActivate, boolean teamworkCostPaid, boolean controlledModifiedCreatureAsCast) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl, madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard, staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId, triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts, alternateCost, spectacle, controlledMountAsCast, controlledFaerieAsCast, collectEvidenceCostPaid, castDuringMainPhase, eventValue, waterbendCostPaid, giftPromised, revealCardFromHandCostPaid, controlledDragonAsCast, treasureManaSpentToActivate, teamworkCostPaid, controlledModifiedCreatureAsCast, false);
    }

    public ConditionContext(
        UUID controllerId,
        UUID sourcePermanentId,
        Permanent sourcePermanent,
        Card sourceCard,
        boolean kicked,
        boolean buyback,
        boolean prowl,
        boolean madness,
        boolean castForForetell,
        boolean overloaded,
        Zone sourceZone,
        int xValue,
        UUID targetId,
        Card triggeringCard,
        boolean staticEvaluation,
        boolean putCounterCostPaid,
        boolean beholdCostPaid,
        UUID triggeringPermanentId,
        Integer triggeringPermanentPowerAtTrigger,
        Card sacrificedCard,
        List<String> repeatedAdditionalCosts,
        boolean alternateCost,
        boolean spectacle,
        boolean controlledMountAsCast,
        boolean controlledFaerieAsCast,
        boolean collectEvidenceCostPaid,
        boolean castDuringMainPhase,
        int eventValue,
        boolean waterbendCostPaid,
        boolean giftPromised,
        boolean revealCardFromHandCostPaid,
        boolean controlledDragonAsCast
, int treasureManaSpentToActivate, boolean teamworkCostPaid) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl, madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard, staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId, triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts, alternateCost, spectacle, controlledMountAsCast, controlledFaerieAsCast, collectEvidenceCostPaid, castDuringMainPhase, eventValue, waterbendCostPaid, giftPromised, revealCardFromHandCostPaid, controlledDragonAsCast, treasureManaSpentToActivate, teamworkCostPaid, false);
    }

    public ConditionContext(
        UUID controllerId,
        UUID sourcePermanentId,
        Permanent sourcePermanent,
        Card sourceCard,
        boolean kicked,
        boolean buyback,
        boolean prowl,
        boolean madness,
        boolean castForForetell,
        boolean overloaded,
        Zone sourceZone,
        int xValue,
        UUID targetId,
        Card triggeringCard,
        boolean staticEvaluation,
        boolean putCounterCostPaid,
        boolean beholdCostPaid,
        UUID triggeringPermanentId,
        Integer triggeringPermanentPowerAtTrigger,
        Card sacrificedCard,
        List<String> repeatedAdditionalCosts,
        boolean alternateCost,
        boolean spectacle,
        boolean controlledMountAsCast,
        boolean controlledFaerieAsCast,
        boolean collectEvidenceCostPaid,
        boolean castDuringMainPhase,
        int eventValue,
        boolean waterbendCostPaid,
        boolean giftPromised,
        boolean revealCardFromHandCostPaid,
        boolean controlledDragonAsCast
, int treasureManaSpentToActivate) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl, madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard, staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId, triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts, alternateCost, spectacle, controlledMountAsCast, controlledFaerieAsCast, collectEvidenceCostPaid, castDuringMainPhase, eventValue, waterbendCostPaid, giftPromised, revealCardFromHandCostPaid, controlledDragonAsCast, treasureManaSpentToActivate, false);
    }

        public ConditionContext(
        UUID controllerId,
        UUID sourcePermanentId,
        Permanent sourcePermanent,
        Card sourceCard,
        boolean kicked,
        boolean buyback,
        boolean prowl,
        boolean madness,
        boolean castForForetell,
        boolean overloaded,
        Zone sourceZone,
        int xValue,
        UUID targetId,
        Card triggeringCard,
        boolean staticEvaluation,
        boolean putCounterCostPaid,
        boolean beholdCostPaid,
        UUID triggeringPermanentId,
        Integer triggeringPermanentPowerAtTrigger,
        Card sacrificedCard,
        List<String> repeatedAdditionalCosts,
        boolean alternateCost,
        boolean spectacle,
        boolean controlledMountAsCast,
        boolean controlledFaerieAsCast,
        boolean collectEvidenceCostPaid,
        boolean castDuringMainPhase,
        int eventValue,
        boolean waterbendCostPaid,
        boolean giftPromised,
        boolean revealCardFromHandCostPaid,
        boolean controlledDragonAsCast
) {
            this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl, madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard, staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId, triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts, alternateCost, spectacle, controlledMountAsCast, controlledFaerieAsCast, collectEvidenceCostPaid, castDuringMainPhase, eventValue, waterbendCostPaid, giftPromised, revealCardFromHandCostPaid, controlledDragonAsCast, 0);
        }

    public ConditionContext {
        repeatedAdditionalCosts = repeatedAdditionalCosts == null
                ? List.of()
                : List.copyOf(repeatedAdditionalCosts);
        if (resolutionResults == null) {
            resolutionResults = ResolutionResults.EMPTY;
        }
    }

    public ConditionContext(
            UUID controllerId, UUID sourcePermanentId, Permanent sourcePermanent, Card sourceCard,
            boolean kicked, boolean buyback, boolean prowl, boolean madness,
            boolean castForForetell, boolean overloaded, Zone sourceZone, int xValue,
            UUID targetId, Card triggeringCard, boolean staticEvaluation,
            boolean putCounterCostPaid, boolean beholdCostPaid, UUID triggeringPermanentId,
            Integer triggeringPermanentPowerAtTrigger, Card sacrificedCard,
            List<String> repeatedAdditionalCosts, boolean alternateCost, boolean spectacle,
            boolean controlledMountAsCast, boolean collectEvidenceCostPaid,
            boolean castDuringMainPhase, int eventValue, boolean waterbendCostPaid) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl,
                madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard,
                staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId,
                triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts,
                alternateCost, spectacle, controlledMountAsCast, false, collectEvidenceCostPaid,
                castDuringMainPhase, eventValue, waterbendCostPaid, false,
                false, false, 0);
    }

    public ConditionContext(
            UUID controllerId, UUID sourcePermanentId, Permanent sourcePermanent, Card sourceCard,
            boolean kicked, boolean buyback, boolean prowl, boolean madness,
            boolean castForForetell, boolean overloaded, Zone sourceZone, int xValue,
            UUID targetId, Card triggeringCard, boolean staticEvaluation,
            boolean putCounterCostPaid, boolean beholdCostPaid, UUID triggeringPermanentId,
            Integer triggeringPermanentPowerAtTrigger, Card sacrificedCard,
            List<String> repeatedAdditionalCosts, boolean alternateCost, boolean spectacle,
            boolean controlledMountAsCast, boolean controlledFaerieAsCast,
            boolean castDuringMainPhase, int eventValue) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl,
                madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard,
                staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId,
                triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts,
                alternateCost, spectacle, controlledMountAsCast, controlledFaerieAsCast, false,
                castDuringMainPhase, eventValue, false, false, false, false, 0);
    }

    public ConditionContext(UUID controllerId, UUID sourcePermanentId, Permanent sourcePermanent,
                            Card sourceCard, boolean kicked, boolean buyback, boolean prowl,
                            boolean madness, boolean castForForetell, boolean overloaded,
                            Zone sourceZone, int xValue, UUID targetId, Card triggeringCard,
                            boolean staticEvaluation, boolean putCounterCostPaid,
                            boolean beholdCostPaid, UUID triggeringPermanentId,
                            Integer triggeringPermanentPowerAtTrigger, Card sacrificedCard,
                            List<String> repeatedAdditionalCosts, boolean alternateCost,
                            boolean spectacle) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl,
                madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard,
                staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId,
                triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts,
                alternateCost, spectacle, false, false, false, 0, false);
    }

    public ConditionContext(UUID controllerId, UUID sourcePermanentId, Permanent sourcePermanent,
                            Card sourceCard, boolean kicked, boolean buyback, boolean prowl,
                            boolean madness, boolean castForForetell, boolean overloaded,
                            Zone sourceZone, int xValue, UUID targetId, Card triggeringCard,
                            boolean staticEvaluation, boolean putCounterCostPaid,
                            boolean beholdCostPaid, UUID triggeringPermanentId,
                            Integer triggeringPermanentPowerAtTrigger, Card sacrificedCard,
                            List<String> repeatedAdditionalCosts, boolean alternateCost,
                            int eventValue) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl,
                madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard,
                staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId,
                triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts,
                alternateCost, false, false, false, false, eventValue, false);
    }

    public ConditionContext(UUID controllerId, UUID sourcePermanentId, Permanent sourcePermanent,
                            Card sourceCard, boolean kicked, boolean buyback, boolean prowl,
                            boolean madness, boolean castForForetell, boolean overloaded,
                            Zone sourceZone, int xValue, UUID targetId, Card triggeringCard,
                            boolean staticEvaluation, boolean putCounterCostPaid,
                            boolean beholdCostPaid, UUID triggeringPermanentId,
                            Integer triggeringPermanentPowerAtTrigger, Card sacrificedCard,
                            List<String> repeatedAdditionalCosts, boolean alternateCost) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl,
                madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard,
                staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId,
                triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts,
                alternateCost, false);
    }

    public ConditionContext(UUID controllerId, UUID sourcePermanentId, Permanent sourcePermanent,
                            Card sourceCard, boolean kicked, boolean buyback, boolean prowl,
                            boolean madness, boolean castForForetell, boolean overloaded,
                            Zone sourceZone, int xValue, UUID targetId, Card triggeringCard,
                            boolean staticEvaluation, boolean putCounterCostPaid,
                            boolean beholdCostPaid, UUID triggeringPermanentId,
                            Integer triggeringPermanentPowerAtTrigger, Card sacrificedCard,
                            List<String> repeatedAdditionalCosts) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl,
                madness, castForForetell, overloaded, sourceZone, xValue, targetId, triggeringCard,
                staticEvaluation, putCounterCostPaid, beholdCostPaid, triggeringPermanentId,
                triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts, false, false);
    }

    public ConditionContext(UUID controllerId, UUID sourcePermanentId, Permanent sourcePermanent,
                            Card sourceCard, boolean kicked, boolean buyback, boolean prowl,
                            boolean madness, boolean overloaded, Zone sourceZone, int xValue,
                            UUID targetId, Card triggeringCard, boolean staticEvaluation,
                            boolean putCounterCostPaid, UUID triggeringPermanentId,
                            Integer triggeringPermanentPowerAtTrigger, Card sacrificedCard,
                            List<String> repeatedAdditionalCosts) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl,
                madness, false, overloaded, sourceZone, xValue, targetId, triggeringCard,
                staticEvaluation, putCounterCostPaid, false, triggeringPermanentId,
                triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts);
    }

    public ConditionContext(UUID controllerId, UUID sourcePermanentId, Permanent sourcePermanent,
                            Card sourceCard, boolean kicked, boolean buyback, boolean prowl,
                            boolean madness, boolean overloaded, Zone sourceZone, int xValue,
                            UUID targetId, Card triggeringCard, boolean staticEvaluation,
                            boolean putCounterCostPaid, UUID triggeringPermanentId,
                            Integer triggeringPermanentPowerAtTrigger, Card sacrificedCard) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl,
                madness, overloaded, sourceZone, xValue, targetId, triggeringCard, staticEvaluation,
                putCounterCostPaid, triggeringPermanentId, triggeringPermanentPowerAtTrigger,
                sacrificedCard, List.of());
    }

    public ConditionContext(UUID controllerId, UUID sourcePermanentId, Permanent sourcePermanent,
                            Card sourceCard, boolean kicked, boolean buyback, boolean prowl,
                            boolean madness, boolean overloaded, Zone sourceZone, int xValue,
                            UUID targetId, Card triggeringCard, boolean staticEvaluation,
                            boolean putCounterCostPaid, UUID triggeringPermanentId,
                            Integer triggeringPermanentPowerAtTrigger, Card sacrificedCard,
                            List<String> repeatedAdditionalCosts, boolean alternateCost) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl,
                madness, false, overloaded, sourceZone, xValue, targetId, triggeringCard,
                staticEvaluation, putCounterCostPaid, false, triggeringPermanentId,
                triggeringPermanentPowerAtTrigger, sacrificedCard, repeatedAdditionalCosts,
                alternateCost, false, false, false, false, 0, false);
    }

    public ConditionContext(UUID controllerId, UUID sourcePermanentId, Permanent sourcePermanent,
                            Card sourceCard, boolean kicked, boolean buyback, boolean prowl,
                            boolean overloaded, Zone sourceZone, int xValue, UUID targetId,
                            Card triggeringCard, boolean staticEvaluation,
                            boolean putCounterCostPaid, UUID triggeringPermanentId) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl,
                false, false, overloaded, sourceZone, xValue, targetId, triggeringCard,
                staticEvaluation, putCounterCostPaid, false, triggeringPermanentId,
                null, null, List.of());
    }

    public ConditionContext(UUID controllerId, UUID sourcePermanentId, Permanent sourcePermanent,
                            Card sourceCard, boolean kicked, boolean buyback, boolean prowl,
                            boolean overloaded, Zone sourceZone, int xValue, UUID targetId,
                            Card triggeringCard, boolean staticEvaluation) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl,
                overloaded, sourceZone, xValue, targetId, triggeringCard, staticEvaluation,
                false, null);
    }

    public ConditionContext(UUID controllerId, UUID sourcePermanentId, Permanent sourcePermanent,
                            Card sourceCard, boolean kicked, boolean buyback, boolean prowl,
                            boolean overloaded, Zone sourceZone, int xValue, UUID targetId,
                            Card triggeringCard, boolean staticEvaluation,
                            boolean putCounterCostPaid) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl,
                overloaded, sourceZone, xValue, targetId, triggeringCard, staticEvaluation,
                putCounterCostPaid, null);
    }

    public ConditionContext(UUID controllerId, UUID sourcePermanentId, Permanent sourcePermanent,
                            Card sourceCard, boolean kicked, boolean buyback, boolean prowl,
                            boolean overloaded, Zone sourceZone, int xValue, UUID targetId,
                            Card triggeringCard, boolean staticEvaluation,
                            UUID triggeringPermanentId) {
        this(controllerId, sourcePermanentId, sourcePermanent, sourceCard, kicked, buyback, prowl,
                overloaded, sourceZone, xValue, targetId, triggeringCard, staticEvaluation,
                false, triggeringPermanentId);
    }

    public static ConditionContext forStackEntry(StackEntry entry) {
        UUID sourcePermanentId = entry.getSourcePermanentId() != null
                ? entry.getSourcePermanentId()
                : entry.getSourcePermanentSnapshot() == null
                        ? null : entry.getSourcePermanentSnapshot().getId();
        Zone sourceZone = entry.getSourceZone() != null
                ? entry.getSourceZone()
                : entry.getSourcePermanentSnapshot() == null
                        ? null : entry.getSourcePermanentSnapshot().getCastFromZone();
        return new ConditionContext(entry.getControllerId(), sourcePermanentId,
                entry.getSourcePermanentSnapshot(), entry.getCard(), entry.isKicked(), entry.isBuyback(),
                entry.isProwl(), entry.isMadness(), entry.isCastForForetell(), entry.isOverloaded(),
                sourceZone, entry.getXValue(), entry.getTargetId(),
                entry.getDiscardedCardSnapshot() != null
                        ? entry.getDiscardedCardSnapshot() : entry.getExiledCostCardSnapshot(), false,
                entry.isPutCounterCostPaid(), entry.isBeholdCostPaid(), entry.getTriggeringPermanentId(),
                entry.getTriggeringPermanentPowerAtTrigger(), entry.getSacrificedCard() != null
                        ? entry.getSacrificedCard() : entry.getSacrificedCardSnapshot(),
                entry.getRepeatedAdditionalCosts(), entry.isAlternateCost(), entry.isSpectacle(),
                entry.isControlledMountAsCast(), entry.isControlledFaerieAsCast(),
                entry.isCollectEvidenceCostPaid(),
                entry.isCastDuringMainPhase(), entry.getEventValue(), entry.isWaterbendCostPaid(),
                entry.isGiftPromised(), entry.isRevealCardFromHandCostPaid(),
                entry.isControlledDragonAsCast(), entry.getActivationTreasureManaSpent(), entry.isTeamworkCostPaid(), entry.isControlledModifiedCreatureAsCast(), entry.isUncastCopy(),
                entry.getAttackedTargetId(), entry.getResolutionResults(), entry.sourceCardGraveyardEntryVersion(),
                entry.isCasualtyCostPaid(), entry.getTriggeringSpellSnapshot(), entry.getSacrificedPermanentSnapshot(),
                entry);
    }

    /**
     * The context a condition inside an amount ({@code FixedIfCondition}) is judged in: that of the entry the amount is
     * read for, when there is one, with the controller, source, target, X and event value the amount is read with.
     */
    static ConditionContext forAmount(AmountContext amount) {
        StackEntry entry = amount.stackEntry();
        Permanent source = amount.sourcePermanent();
        return (entry == null ? forCard(amount.sourceCard(), amount.controllerId()) : forStackEntry(entry))
                .withControllerId(amount.controllerId())
                .withSourceCard(amount.sourceCard())
                .withSourcePermanentId(source == null ? null : source.getId())
                .withSourcePermanent(source)
                .withKicked(entry != null && entry.isKicked() || source != null && source.isKicked())
                .withMadness(amount.madness())
                .withXValue(amount.xValue())
                .withTargetId(amount.targetPermanentId())
                .withEventValue(amount.eventValue())
                .withTriggeringPermanentId(amount.triggeringPermanentId())
                .withGainLink(amount.gainLink())
                .withTriggeringSpell(amount.triggeringSpell())
                .withAttackedTargetId(amount.attackedTargetId())
                .withTreasureManaSpentToActivate(amount.treasureManaSpentToActivate())
                .withStaticEvaluation(amount.staticEvaluation());
    }

    public static ConditionContext forPermanent(Permanent permanent, UUID controllerId) {
        return new ConditionContext(controllerId, permanent.getId(), permanent,
                permanent.getCard(), permanent.isKicked(), false, permanent.isProwl(), permanent.isMadness(), false, false,
                null, 0, null, null, false, false, false, null, null, null,
                permanent.getRepeatedAdditionalCosts(), permanent.isAlternateCost(),
                permanent.isSpectacle(), false, permanent.isCollectEvidenceCostPaid(), false, 0,
                permanent.isWaterbendCostPaid());
    }

    public static ConditionContext forStaticEffect(Permanent source, UUID controllerId) {
        return new ConditionContext(controllerId, source.getId(), source,
                source.getCard(), source.isKicked(), false, source.isProwl(), source.isMadness(), false, false,
                null, 0, null, null, true, false, false, null, null, null,
                source.getRepeatedAdditionalCosts(), source.isAlternateCost(),
                source.isSpectacle(), false, source.isCollectEvidenceCostPaid(), false, 0,
                source.isWaterbendCostPaid());
    }

    public static ConditionContext forCasting(UUID castingPlayerId) {
        return forCasting(castingPlayerId, false, false);
    }

    public static ConditionContext forCasting(UUID castingPlayerId, boolean collectEvidenceCostPaid) {
        return forCasting(castingPlayerId, false, null, collectEvidenceCostPaid);
    }

    public static ConditionContext forCasting(UUID castingPlayerId, boolean kicked,
                                               boolean collectEvidenceCostPaid) {
        return forCasting(castingPlayerId, kicked, null, collectEvidenceCostPaid);
    }

    public static ConditionContext forCasting(UUID castingPlayerId, Zone sourceZone,
                                               boolean collectEvidenceCostPaid) {
        return forCasting(castingPlayerId, false, sourceZone, collectEvidenceCostPaid);
    }

    public static ConditionContext forCasting(UUID castingPlayerId, boolean kicked, Zone sourceZone,
                                               boolean collectEvidenceCostPaid) {
        return new ConditionContext(castingPlayerId, null, null, null,
                kicked, false, false, false, false, false, sourceZone, 0, null, null, false,
                false, false, null, null, null, List.of(), false, false, false,
                collectEvidenceCostPaid, false, 0, false);
    }

    public static ConditionContext forCard(Card card, UUID controllerId) {
        return new ConditionContext(controllerId, null, null, card,
                false, false, false, false, null, 0, null, null, false);
    }
}
