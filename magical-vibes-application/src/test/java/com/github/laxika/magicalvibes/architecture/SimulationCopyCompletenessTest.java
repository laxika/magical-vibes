package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks that a simulation copy ({@link GameData#simulationCopy()}) carries every field of the game, its permanents and
 * its stack entries, with a value of its own for what can change. A field nobody remembers to copy vanishes from every
 * simulation, silently, and the AI plans against a game that differs from the real one; a mutable value shared with
 * the copy lets an imagined move change the real game.
 *
 * <p>{@link SimulationCopyProbe} fills and compares the fields by their types, so a new field is checked as it is. One
 * that must not be copied, or that may be shared, is listed here with the reason.
 */
class SimulationCopyCompletenessTest {

    /**
     * Fields {@code simulationCopy()} intentionally does not carry. Each entry needs a reason;
     * an entry without one is a bug being hidden rather than a decision being recorded.
     */
    private static final Map<String, String> DELIBERATELY_NOT_COPIED = Map.ofEntries(
            Map.entry("GameData.session",
                    "A copy starts a session of its own, with a lock of its own (GameRegistrySessionTest)."),
            Map.entry("GameData.simulation", "True on every copy."),
            Map.entry("GameData.queuedTriggerRecords",
                    "Copied with the queued interactions that are its keys, so it can't be tried alone "
                            + "(GameDataDeepCopyTest)."),
            Map.entry("RulesEventLog.suppressDepth",
                    "Only non-zero while a zone is refilled without moving a card, a synchronous engine call."),
            Map.entry("ManaPool.openSpendLogs",
                    "Open only while one payment is spent, a synchronous engine call."),
            Map.entry("ManaPool.openProductions",
                    "Open only while one mana ability resolves (documented on the field)."),
            Map.entry("RulesEventLog.onClose", "A callback into its own game."),
            Map.entry("RulesEventLog.resolvingController", "A callback into its own game."),
            Map.entry("RulesEventLog.turnStamp", "A callback into its own game."),
            Map.entry("InteractionState.triggerRecordInHand", "A callback into its own game."),
            Map.entry("InteractionState.withoutTriggerRecord", "A callback into its own game."),
            Map.entry("GameData.exileZone",
                    "The list behind exiledCards: the copy fills it through copy.exiledCards, which wraps the copy's "
                            + "own exileZone."),
            Map.entry("GameData.layeredBoardCache",
                    "A simulation copy must start with a cold CR 613 board cache so a simulated board can "
                            + "never be served for the real game or vice versa (documented on the field)."),
            Map.entry("GameData.revertableManaActivations",
                    "The MTGO-style cancel-casting window belongs to a human client mid-payment. Nothing in "
                            + "simulation reads it, and copying it aliased live-game StackEntry objects into "
                            + "the copy — which could not even work there, since simulationCopy deep-copies "
                            + "pendingManaAbilityTriggers into new instances and StackEntry uses identity "
                            + "equality, so the copied entries' removeAll would match nothing."),
            Map.entry("GameData.pendingRevertableManaActivation",
                    "Scratch state spanning a single colour prompt, for the same cancel-casting window as "
                            + "revertableManaActivations above; a simulation copy must start with none owed."),
            Map.entry("GameData.rulesObserver",
                    "The test fixtures' rules event recorder watches the real game only; a simulation copy recording "
                            + "into it would mix the AI's imagined triggers and rules events into the test's."),
            Map.entry("GameData.interactionWithoutTriggerRecord",
                    "A test-fixture audit hook, null in real games; like rulesObserver it watches the real game only."),
            Map.entry("GameData.triggerRecordLeftBehind",
                    "A test-fixture audit hook, null in real games; like rulesObserver it watches the real game only."),
            Map.entry("GameData.triggerRoutingDepth",
                    "Only non-zero inside routeTriggeredAbility's try/finally, a synchronous engine call, so it is "
                            + "always 0 when the AI takes a copy."),
            Map.entry("GameData.triggerRecordHandedOff",
                    "Restored by endTriggerRouting in the same try/finally as triggerRoutingDepth, so it is always "
                            + "false when the AI takes a copy."),
            Map.entry("GameData.faceUpSchemeSourceViews",
                    "A lazily rebuilt cache of Permanent views of the live game's schemes; copies start empty "
                            + "(documented on the field)."),
            Map.entry("GameData.exileEntryShuffleBatchOwners",
                    "Null outside one batch of creatures entering from exile together, which never spans a mutation "
                            + "(documented on the field)."),
            Map.entry("GameData.combatDamageStateInProgress",
                    "Only set while a combat damage step's damage events run; a waiting step is in "
                            + "pendingCombatDamageState, which is copied (documented on the field)."),
            Map.entry("GameData.damageGatheredAtOnce",
                    "Only set while DamageSupport.dealAtOnce gathers what several sources would deal, a synchronous "
                            + "engine call that asks nothing, so it is always null when the AI takes a copy."));

    /** Fields whose value a copy shares with the original, each with why it can. */
    private static final Map<String, String> SHARED = Map.ofEntries(
            Map.entry("StackEntry.cardCountsBeforeResolution", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.changedColorsWhenLeftStack", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.colorsSpentToCast", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.drawReplacementsApplied", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.foretellTurnsTakenAtExile", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.producedManaColors", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.acceptedPlayerIds", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.resolutionExiledCardIds", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.addingUpSteps", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.playerRuns", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.sourceAttachmentIds", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.begunLibrarySearches", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.triggeringSpellTargetIds", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.triggeringCards", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.sacrificedCardGraveyardVersions", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.activatedAbilityExiledCardIds", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.activatedAbilityExiledCards", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.triggeringPermanentIds", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.drawsAwaitingAnswer", "Replaced as a whole, never changed in place."),
            Map.entry("StackEntry.lastKnownTargetColors",
                    "Its values are replaced as a whole, never changed in place."),
            Map.entry("StackEntry.noncombatExcessDamageTriggerEffectsFired",
                    "Its sets are copied; the keys in them never change."),
            Map.entry("Permanent.delvedCards", "Replaced as a whole, never changed in place."),
            Map.entry("Permanent.repeatedAdditionalCosts", "Replaced as a whole, never changed in place."),
            Map.entry("GameData.spellCastSplicedNames",
                    "Its values are replaced as a whole, never changed in place."),
            Map.entry("GameData.perpetualAbilityGrants",
                    "Its values are replaced as a whole, never changed in place."),
            Map.entry("GameData.perpetualCardColors", "Its values are replaced as a whole, never changed in place."),
            Map.entry("GameData.perpetualCardSupertypes",
                    "Its values are replaced as a whole, never changed in place."),
            Map.entry("GameData.perpetualAlternateCasts",
                    "Its values are replaced as a whole, never changed in place."),
            Map.entry("GameData.foretoldCardTurnsTaken",
                    "Its values are replaced as a whole, never changed in place."),
            Map.entry("GameData.exiledCardCounters", "Its values are replaced as a whole, never changed in place."),
            Map.entry("GameData.pendingDrawExtraRedirectsApplied",
                    "Its values are replaced as a whole, never changed in place."),
            Map.entry("GameData.drawReplacementsAppliedToCurrentDraw",
                    "Its values are replaced as a whole, never changed in place."),
            Map.entry("GameData.unreplacedDrawnCards", "Its values are replaced as a whole, never changed in place."),
            Map.entry("GameData.simultaneousDyingTriggerKeywordInstances",
                    "Its values are replaced as a whole, never changed in place."),
            Map.entry("GameData.turnHistory", "An immutable, persistent list (documented on TurnHistory)."),
            Map.entry("GameData.wholeTurnHistoryAtPartEnd",
                    "An immutable, persistent list (documented on TurnHistory)."),
            Map.entry("GameData.turnHistoryAtPartEnd", "An immutable, persistent list (documented on TurnHistory)."),
            Map.entry("GameData.costCounters", "Replaced as a whole, never changed in place."),
            Map.entry("GraveyardTargetOperationState.effects", "Replaced as a whole, never changed in place."),
            Map.entry("GameData.castCostDetermination",
                    "Copied until it is locked in; from then on it never changes."),
            Map.entry("CastCostDetermination.changes", "Its keys are never changed."),
            Map.entry("SpellCastReplay.lockedCosts", "Locked in, so it never changes."),
            Map.entry("GraveyardTargetOperationState.spellGraveyardCardIdsByEffect",
                    "Its values are replaced as a whole, never changed in place."),
            Map.entry("CloneOperationState.copyablePermanentIds",
                    "Replaced as a whole, never changed in place."),
            Map.entry("CloneOperationState.additionalTypesOverride",
                    "Replaced as a whole, never changed in place."),
            Map.entry("CloneOperationState.cardTypesOverride",
                    "Replaced as a whole, never changed in place."),
            Map.entry("CloneOperationState.additionalActivatedAbilities",
                    "Replaced as a whole, never changed in place."),
            Map.entry("CloneOperationState.additionalSupertypesOverride",
                    "Replaced as a whole, never changed in place."),
            Map.entry("CloneOperationState.removedSupertypesOverride",
                    "Replaced as a whole, never changed in place."),
            Map.entry("CloneOperationState.additionalKeywordsOverride",
                    "Replaced as a whole, never changed in place."),
            Map.entry("CloneOperationState.additionalColorsOverride",
                    "Replaced as a whole, never changed in place."),
            Map.entry("CloneOperationState.additionalSubtypesOverride",
                    "Replaced as a whole, never changed in place."),
            Map.entry("CloneOperationState.additionalAbilities",
                    "Replaced as a whole, never changed in place."),
            Map.entry("CloneOperationState.reflexiveEffects",
                    "Replaced as a whole, never changed in place."),
            Map.entry("CloneOperationState.owedReflexiveAbilities",
                    "Replaced as a whole, never changed in place."),
            Map.entry("CloneOperationState.selectedGraveyardCopyCardIds",
                    "Replaced as a whole, never changed in place."),
            Map.entry("GraveyardTargetOperationState.castCostCards",
                    "Replaced as a whole, never changed in place."),
            Map.entry("GraveyardTargetOperationState.chooseCardAnswer",
                    "Replaced as a whole, never changed in place."),
            Map.entry("GraveyardTargetOperationState.chooseCardPicked",
                    "Replaced as a whole, never changed in place."),
            Map.entry("GraveyardTargetOperationState.repeatedAdditionalCosts",
                    "Replaced as a whole, never changed in place."),
            Map.entry("PendingMayAbility.triggeringSpellSnapshot", "A snapshot of the spell, never changed once taken."),
            Map.entry("TokenCopyBatch.sourcePermanent", "Read only for its attack target."),
            Map.entry("GraveyardTargetOperationState.attackingPermanentSnapshots",
                    "Last-known snapshots, never changed once taken."),
            Map.entry("GraveyardTargetOperationState.pendingSpellGraveyardChoiceEffects",
                    "Replaced as a whole, never changed in place."),
            Map.entry("ToPermanent.reflectionSource", "Only read, as what dealt the damage."),
            Map.entry("ToPermanent.dealer", "Only read, as what dealt the damage."),
            Map.entry("ToPermanent.entry", "Only read, as what dealt the damage."),
            Map.entry("SimultaneousTokenEntry.pausedIn",
                    "Only compared by identity; the resolving entry or one on the stack is the copy's own."),
            Map.entry("TokenCopyBatch.entry",
                    "Read as the copies are made; not mapped to the copy's own resolving entry."),
            Map.entry("GameData.turnStartSnapshot", "Only read; restoring the turn restores a copy of it."),
            Map.entry("PendingMayAbility.sourcePermanentSnapshot",
                    "A last-known snapshot, never changed once taken."),
            Map.entry("DiscardFollowUp.thenEffectSourcePermanentSnapshot",
                    "A last-known snapshot, never changed once taken."),
            Map.entry("GameData.combatDamageBlockerMap", "Replaced as a whole, never changed in place."),
            Map.entry("PendingConnive.lastKnownSource", "A last-known snapshot, never changed once taken."),
            Map.entry("ToPermanent.target", "A last-known snapshot, never changed once taken."),
            Map.entry("HeldLeaveSnapshots.permanents", "A last-known snapshot, never changed once taken."),
            Map.entry("HeldLeaveSnapshots.creatures", "A last-known snapshot, never changed once taken."),
            Map.entry("GameData.simultaneousDyingCreatures", "A last-known snapshot, never changed once taken."),
            Map.entry("GameData.simultaneousDyingPermanents", "A last-known snapshot, never changed once taken."));

    private final SimulationCopyProbe.Exceptions exceptions =
            new SimulationCopyProbe.Exceptions(DELIBERATELY_NOT_COPIED.keySet(), SHARED.keySet());

    @Test
    @DisplayName("simulationCopy() gives the copy its own value of every GameData field")
    void simulationCopyCoversEveryField() {
        assertThat(uncopiedGameDataFields())
                .as("GameData fields an AI simulation copy loses or shares with the real game")
                .isEmpty();
    }

    @Test
    @DisplayName("A copy of a stack entry has its own value of every StackEntry field")
    void stackEntryCopyCoversEveryField() {
        assertThat(uncopiedStackEntryFields())
                .as("StackEntry fields a copy loses or shares with the original")
                .isEmpty();
    }

    @Test
    @DisplayName("A copy of a permanent has its own value of every Permanent field")
    void permanentCopyCoversEveryField() {
        assertThat(uncopiedPermanentFields())
                .as("Permanent fields a copy loses or shares with the original")
                .isEmpty();
    }

    @Test
    @DisplayName("Every listed exception is still one")
    void exceptionsAreMet() {
        uncopiedGameDataFields();
        uncopiedStackEntryFields();
        uncopiedPermanentFields();

        assertThat(exceptions.met())
                .as("A listed field no longer exists or is copied like any other: drop its entry")
                .containsAll(exceptions.skipped()).containsAll(exceptions.shared());
    }

    private List<String> uncopiedGameDataFields() {
        return SimulationCopyProbe.uncopiedFields(GameData.class,
                () -> new GameData(UUID.randomUUID(), "game", UUID.randomUUID(), "player"),
                GameData::simulationCopy, exceptions);
    }

    private List<String> uncopiedStackEntryFields() {
        return SimulationCopyProbe.uncopiedFields(StackEntry.class,
                () -> new StackEntry(new Card(), UUID.randomUUID()), StackEntry::new, exceptions);
    }

    private List<String> uncopiedPermanentFields() {
        return SimulationCopyProbe.uncopiedFields(Permanent.class,
                () -> new Permanent(new Card()), Permanent::new, exceptions);
    }
}
