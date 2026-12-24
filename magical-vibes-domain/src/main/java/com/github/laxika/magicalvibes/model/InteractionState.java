package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

@InCopies(InCopies.Treatment.COPIED)
public class InteractionState {

    /**
     * An interaction set aside, with its stable decision identity, while a nested prompt is
     * answered first (see {@link #openNestedPromptWindow()}).
     */
    public record SuspendedInteraction(PendingInteraction interaction, UUID decisionId, StackEntry triggerRecord) {
    }

    // --- Core state ---
    /** The currently active interaction — the registry handler owns prompting, answer
     *  handling, and reconnect replay. */
    private PendingInteraction activeInteraction;
    /** Stable identity shared by the initial decision delivery and every reconnect replay. */
    private UUID activeDecisionId;
    /**
     * The record of the trigger event the active interaction is a choice for, taken from the game's hand as the
     * interaction began ({@code GameData.handOffTriggerRecord}), or {@code null}. It is in hand again while the
     * interaction's answer is handled.
     */
    private StackEntry activeTriggerRecord;
    @InCopies(value = InCopies.Treatment.LEFT_OUT, why = "A callback into the game it belongs to.")
    private final Supplier<StackEntry> triggerRecordInHand;
    @InCopies(value = InCopies.Treatment.LEFT_OUT, why = "A callback into the game it belongs to.")
    private final Consumer<PendingInteraction> withoutTriggerRecord;
    /** Outer interactions waiting for the nested prompts begun under them, innermost first. */
    private final Deque<SuspendedInteraction> suspendedInteractions = new ArrayDeque<>();
    /** The decision a nested-prompt window is open under, or {@code null} when none is open. */
    private UUID nestedPromptWindowDecisionId;

    // --- Independent fields (lifecycle not tied to a single begin/clear cycle) ---
    private PermanentChoiceContext permanentChoiceContext;
    private Card pendingAuraCard;
    private Card pendingAuraOriginalCard;
    private BattlefieldEntryRequest pendingAuraEntryRequest;
    private UUID pendingAuraOwnerId;
    private EnterWithCountersEffect pendingAuraEntryReplacement;
    private ReturnCardFromGraveyardEffect pendingAuraGraveyardReturn;
    private StackEntry pendingAuraResolutionEntry;
    private UUID pendingEquipmentAttachEquipmentId;
    private UUID pendingEquipmentAttachTargetId;

    public InteractionState() {
        this(() -> null, interaction -> { });
    }

    /**
     * An interaction state that takes the trigger record a game has in hand as an interaction begins, and reports
     * an interaction begun without one.
     */
    public InteractionState(Supplier<StackEntry> triggerRecordInHand,
                            Consumer<PendingInteraction> withoutTriggerRecord) {
        this.triggerRecordInHand = triggerRecordInHand;
        this.withoutTriggerRecord = withoutTriggerRecord;
    }

    // ========================================================================
    // Core awaiting input
    // ========================================================================

    public boolean isAwaitingInput() {
        return this.activeInteraction != null;
    }

    /** Marks the given registry-managed interaction as the currently active one. */
    public void beginInteraction(PendingInteraction interaction) {
        beginInteraction(interaction, UUID.randomUUID());
    }

    /**
     * Restores an interaction with an existing stable identity (used by simulation copies). Inside
     * an open nested-prompt window the interaction the window was opened under is suspended
     * instead of overwritten.
     */
    public void beginInteraction(PendingInteraction interaction, UUID decisionId) {
        if (nestsNewPrompt()) {
            suspendedInteractions.push(new SuspendedInteraction(activeInteraction, activeDecisionId,
                    activeTriggerRecord));
        }
        this.activeInteraction = interaction;
        this.activeDecisionId = decisionId;
        this.activeTriggerRecord = triggerRecordInHand.get();
        if (this.activeTriggerRecord == null) {
            withoutTriggerRecord.accept(interaction);
        }
    }

    /**
     * Begins {@code interaction} ahead of the active one, which is suspended, with its stable decision identity,
     * until the new one is answered ({@link #resumeSuspendedInteraction()}). With nothing active it simply begins.
     * For a triggered mana ability's own question, which is asked as the ability resolves at once (CR 605.4a), even
     * while another prompt (a payment's, or another mana ability's) is open.
     */
    public void beginInteractionAhead(PendingInteraction interaction) {
        if (activeInteraction != null && !nestsNewPrompt()) {
            suspendedInteractions.push(new SuspendedInteraction(activeInteraction, activeDecisionId,
                    activeTriggerRecord));
            clearAwaitingInput();
        }
        beginInteraction(interaction);
    }

    /** The record of the trigger event the active interaction is a choice for, or {@code null}. */
    public StackEntry activeTriggerRecord() {
        return this.activeTriggerRecord;
    }

    /** The records of the active and of every suspended interaction, without the interactions that have none. */
    public List<StackEntry> triggerRecords() {
        List<StackEntry> records = new ArrayList<>();
        if (activeTriggerRecord != null) {
            records.add(activeTriggerRecord);
        }
        for (SuspendedInteraction suspended : suspendedInteractions) {
            if (suspended.triggerRecord() != null) {
                records.add(suspended.triggerRecord());
            }
        }
        return records;
    }

    /**
     * Swaps the active interaction for an equivalent record, keeping {@link #activeDecisionId()}.
     * Only for presentation-only refinements made before the prompt is projected (the projector
     * reads the live record at dispatch time), never for changing what is being decided — the
     * decision identity must stay stable for reconnect replay and answer matching.
     */
    public void replaceActiveInteraction(PendingInteraction interaction) {
        if (this.activeInteraction == null) {
            throw new IllegalStateException("No active interaction to replace");
        }
        this.activeInteraction = interaction;
    }

    /** The active registry-managed interaction, or {@code null} when none is active. */
    public PendingInteraction activeInteraction() {
        return this.activeInteraction;
    }

    public UUID activeDecisionId() {
        return this.activeDecisionId;
    }

    /** The active interaction if it is of the given kind, or {@code null} otherwise. */
    public <T extends PendingInteraction> T activeInteraction(Class<T> type) {
        return type.isInstance(this.activeInteraction) ? type.cast(this.activeInteraction) : null;
    }

    public void clearAwaitingInput() {
        this.activeInteraction = null;
        this.activeDecisionId = null;
        this.activeTriggerRecord = null;
    }

    /**
     * Opens a window in which a prompt begun while the current interaction is active is answered
     * first and the current one is suspended until then, instead of the new prompt waiting behind
     * it. Used while a player activates a mana ability during a mana payment another prompt is
     * asking for (CR 605.3a): the mana ability's own choices are part of that activation.
     * Always paired with {@link #closeNestedPromptWindow()}.
     */
    public void openNestedPromptWindow() {
        this.nestedPromptWindowDecisionId = this.activeDecisionId;
    }

    public void closeNestedPromptWindow() {
        this.nestedPromptWindowDecisionId = null;
    }

    /**
     * Whether a prompt begun now nests: a nested-prompt window is open and the interaction it was
     * opened under is still the active one.
     */
    public boolean nestsNewPrompt() {
        return activeInteraction != null && nestedPromptWindowDecisionId != null
                && nestedPromptWindowDecisionId.equals(activeDecisionId);
    }

    public boolean hasSuspendedInteraction() {
        return !suspendedInteractions.isEmpty();
    }

    /**
     * Makes the innermost suspended interaction active again, with its original decision
     * identity, once the prompts nested under it are answered.
     *
     * @return {@code false} when an interaction is still active or none is suspended
     */
    public boolean resumeSuspendedInteraction() {
        if (activeInteraction != null || suspendedInteractions.isEmpty()) {
            return false;
        }
        SuspendedInteraction suspended = suspendedInteractions.pop();
        this.activeInteraction = suspended.interaction();
        this.activeDecisionId = suspended.decisionId();
        this.activeTriggerRecord = suspended.triggerRecord();
        return true;
    }

    // ========================================================================
    // Permanent choice context (pre-seed carrier)
    // ========================================================================
    // The ~60 permanent-choice begin sites pre-seed this field with the operation to run when
    // the chosen permanent arrives; PlayerInputService.beginPermanentChoice/beginAnyTargetChoice
    // snapshot it into the active PendingInteraction.PermanentChoice record. It stays a separate
    // field (rather than folding into the record's begin arguments) because its lifecycle spans
    // interactions: e.g. the clone-copy may-choice pre-seeds it before the MAY_ABILITY_CHOICE
    // window, and a decline clears it without any permanent-choice begin ever happening.

    public void setPermanentChoiceContext(PermanentChoiceContext choiceContext) {
        this.permanentChoiceContext = choiceContext;
    }

    public PermanentChoiceContext permanentChoiceContext() {
        return this.permanentChoiceContext;
    }

    public void clearPermanentChoiceContext() {
        this.permanentChoiceContext = null;
    }

    // ========================================================================
    // Pending aura
    // ========================================================================

    public void setPendingAuraCard(Card auraCard) {
        this.pendingAuraCard = auraCard;
    }

    public Card pendingAuraCard() {
        return this.pendingAuraCard;
    }

    public Card consumePendingAuraCard() {
        Card auraCard = this.pendingAuraCard;
        this.pendingAuraCard = null;
        return auraCard;
    }

    public void setPendingAuraOriginalCard(Card originalCard) {
        this.pendingAuraOriginalCard = originalCard;
    }

    public Card consumePendingAuraOriginalCard() {
        Card originalCard = this.pendingAuraOriginalCard;
        this.pendingAuraOriginalCard = null;
        return originalCard;
    }

    /** The paused entry that goes on once what its Aura enchants is chosen (a copied Aura's), if there is one. */
    public void setPendingAuraEntryRequest(BattlefieldEntryRequest entryRequest) {
        this.pendingAuraEntryRequest = entryRequest;
    }

    public BattlefieldEntryRequest consumePendingAuraEntryRequest() {
        BattlefieldEntryRequest entryRequest = this.pendingAuraEntryRequest;
        this.pendingAuraEntryRequest = null;
        return entryRequest;
    }

    public void setPendingAuraOwnerId(UUID ownerId) {
        this.pendingAuraOwnerId = ownerId;
    }

    /** The player the pending Aura enters under the control of, when it isn't the one choosing what it enchants. */
    public UUID pendingAuraOwnerId() {
        return this.pendingAuraOwnerId;
    }

    public UUID consumePendingAuraOwnerId() {
        UUID ownerId = this.pendingAuraOwnerId;
        this.pendingAuraOwnerId = null;
        return ownerId;
    }

    /**
     * Entry replacement (e.g. a shield counter) the pending Aura enters with when it was put onto the
     * battlefield by an effect that also specifies one; {@code null} when none applies.
     */
    public void setPendingAuraEntryReplacement(EnterWithCountersEffect replacement) {
        this.pendingAuraEntryReplacement = replacement;
    }

    public EnterWithCountersEffect consumePendingAuraEntryReplacement() {
        EnterWithCountersEffect replacement = this.pendingAuraEntryReplacement;
        this.pendingAuraEntryReplacement = null;
        return replacement;
    }

    /**
     * The graveyard-return effect whose haste and exile riders apply to the pending Aura once it has
     * been put onto the battlefield; {@code null} when none applies.
     */
    public void setPendingAuraGraveyardReturn(ReturnCardFromGraveyardEffect graveyardReturn) {
        this.pendingAuraGraveyardReturn = graveyardReturn;
    }

    public ReturnCardFromGraveyardEffect consumePendingAuraGraveyardReturn() {
        ReturnCardFromGraveyardEffect graveyardReturn = this.pendingAuraGraveyardReturn;
        this.pendingAuraGraveyardReturn = null;
        return graveyardReturn;
    }

    public void setPendingAuraResolutionEntry(StackEntry entry) {
        this.pendingAuraResolutionEntry = entry;
    }

    public StackEntry consumePendingAuraResolutionEntry() {
        StackEntry entry = this.pendingAuraResolutionEntry;
        this.pendingAuraResolutionEntry = null;
        return entry;
    }

    // ========================================================================
    // Equipment attach
    // ========================================================================

    public void setPendingEquipmentAttach(UUID equipmentPermanentId, UUID targetId) {
        this.pendingEquipmentAttachEquipmentId = equipmentPermanentId;
        this.pendingEquipmentAttachTargetId = targetId;
    }

    public UUID pendingEquipmentAttachEquipmentId() {
        return this.pendingEquipmentAttachEquipmentId;
    }

    public UUID pendingEquipmentAttachTargetId() {
        return this.pendingEquipmentAttachTargetId;
    }

    public void clearPendingEquipmentAttach() {
        this.pendingEquipmentAttachEquipmentId = null;
        this.pendingEquipmentAttachTargetId = null;
    }

}
