package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.TextChangedEffects;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DeferredSpellCopy;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.CopyAbilityRetargetEffect;
import com.github.laxika.magicalvibes.model.effect.CopySpellOrAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.CopySpellRetargetEffect;
import com.github.laxika.magicalvibes.model.effect.EpicEffect;
import com.github.laxika.magicalvibes.model.effect.PsychicBattleRetargetEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentCopierService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Shared copy helpers used by every "normal" Copy effect handler.
 *
 * <p>Extracted verbatim from {@code CopyResolutionService}; behavior is identical.
 */
@Component
public class CopySupport {

    private final TargetTriggers targetTriggers;
    private final GameQueryService gameQueryService;

    /**
     * Whether the ability on the stack carries its own "this ability can't be copied" restriction, as
     * opposed to its source card being uncopyable. Gogo, Master of Mimicry's activated ability is the
     * only such ability: it is identified by the {@link CopySpellOrAbilityEffect#uncopyable()} it
     * resolves.
     */
    public static boolean isAbilityThatCantBeCopied(StackEntry abilityEntry) {
        return abilityEntry.getEffectsToResolve().stream().anyMatch(effect ->
                effect instanceof CopySpellOrAbilityEffect copy && copy.uncopyable());
    }

    /**
     * The spell a resolving spell-cast trigger is about ("that spell"): the spell while it is still on the stack, else
     * the stack entry's triggering spell as it last existed there (CR 608.2h); {@code null} when the entry has none.
     */
    public static StackEntry triggeringSpell(GameData gameData, StackEntry entry) {
        StackEntry snapshot = entry.getTriggeringSpellSnapshot();
        UUID spellCardId = entry.getTriggeringCardId() != null ? entry.getTriggeringCardId()
                : snapshot == null ? null : snapshot.getTargetableId();
        if (spellCardId == null) {
            return null;
        }
        return gameData.stack.stream()
                .filter(candidate -> candidate != entry)
                .filter(candidate -> candidate.isIdentifiedBy(spellCardId))
                .findFirst()
                .orElse(snapshot);
    }

    /** The one object or player every target of {@code spell} names, or {@code null} when it names none or several. */
    public static UUID soleTargetId(StackEntry spell) {
        if (spell == null) {
            return null;
        }
        Set<UUID> targets = new java.util.LinkedHashSet<>();
        if (spell.getTargetId() != null) {
            targets.add(spell.getTargetId());
        }
        targets.addAll(spell.getDeclaredTargetIds());
        targets.addAll(spell.getTargetCardIds());
        return targets.size() == 1 ? targets.iterator().next() : null;
    }

    public CopySupport() {
        this.targetTriggers = null;
        this.gameQueryService = null;
    }

    @Autowired
    public CopySupport(TargetTriggers targetTriggers, GameQueryService gameQueryService) {
        this.targetTriggers = targetTriggers;
        this.gameQueryService = gameQueryService;
    }

    public CopySupport(TargetTriggers targetTriggers) {
        this(targetTriggers, null);
    }

    public void addCopyToStack(GameData gameData, StackEntry copyEntry) {
        addCopyToStack(gameData, copyEntry, true);
    }

    /**
     * Adds a copy and applies global spell-copy replacements once to this copy event.
     *
     * <p>The replacement is disabled for the extra copies created by this method, preventing
     * recursive replacement. Counted copy effects use the overload with {@code false} and adjust
     * their event count before creating the copies.</p>
     */
    public void addCopyToStack(GameData gameData, StackEntry copyEntry, boolean applySpellCopyReplacement) {
        addCopyToStack(gameData, copyEntry, applySpellCopyReplacement, null);
    }

    /** {@link #addCopyToStack(GameData, StackEntry, boolean, PendingMayAbility)} with the spell-copy replacement applied. */
    public void addCopyToStack(GameData gameData, StackEntry copyEntry, PendingMayAbility retargetPrompt) {
        addCopyToStack(gameData, copyEntry, true, retargetPrompt);
    }

    /**
     * Creates a copy whose controller may first choose new targets for it (CR 707.10c: once the targets
     * are decided, the copy is put onto the stack with those targets).
     *
     * <p>With a {@code retargetPrompt} — a {@link CopySpellRetargetEffect} or, for a copy of an activated or triggered
     * ability, {@link CopyAbilityRetargetEffect} prompt naming the copy's id, or the first
     * {@code PsychicBattleRetargetEffect} prompt of a per-target choice — the copy is staged in
     * {@link GameData#stagedCopies} instead of entering the stack, and the prompt is queued ahead of
     * other pending may abilities but after the prompts of copies staged earlier, so copies created
     * together are decided in creation order. {@link #commitDecidedStagedCopies} later puts it onto the
     * stack. Without a prompt the copy is put onto the stack at once. Extra copies from global spell-copy
     * replacements each get their own "choose new targets" prompt.
     * A copy put onto the stack at once makes its targets become the target of it, so it must have its final targets.</p>
     *
     * <p>A staged copy is found through {@link #findStagedOrStackEntry}; code that changes its targets fires no
     * becomes-the-target trigger for it ({@link #isStagedCopy}), because the commit fires them for the final
     * targets. A "choose new targets" prompt is never queued for a copy that is already on the stack.</p>
     *
     * <p>The copy and its extra copies are one copy batch ({@link GameData#inCopyBatch}): what they trigger goes on
     * the stack above all of them. An effect making several copies wraps them all in one batch.</p>
     */
    public void addCopyToStack(GameData gameData, StackEntry copyEntry, boolean applySpellCopyReplacement,
                               PendingMayAbility retargetPrompt) {
        gameData.inCopyBatch(() -> addCopiesToStack(gameData, copyEntry, applySpellCopyReplacement, retargetPrompt));
    }

    private void addCopiesToStack(GameData gameData, StackEntry copyEntry, boolean applySpellCopyReplacement,
                                  PendingMayAbility retargetPrompt) {
        if (retargetPrompt != null) {
            stageCopy(gameData, copyEntry, retargetPrompt);
        } else {
            gameData.stack.add(copyEntry);
            if (targetTriggers != null) {
                gameData.rulesEvents.separately(() -> gameData.rulesEvents.emit(new SpellEvent.Copied(copyEntry, copyEntry.getControllerId())));
                checkBecomesTarget(gameData, copyEntry);
            }
        }

        if (!applySpellCopyReplacement || !isSpellCopy(copyEntry) || gameQueryService == null) {
            return;
        }

        int additionalCopies = gameQueryService.countAdditionalSpellCopies(gameData, copyEntry.getControllerId());
        for (int i = 0; i < additionalCopies; i++) {
            Card extraCopyCard = createCopyCard(copyEntry);
            StackEntry extraCopy = createCopyStackEntry(
                    copyEntry, extraCopyCard, copyEntry.getControllerId(), copyEntry.getTargetId());
            // "The copy gains haste" is about each copy the effect makes.
            copyEntry.getKeywordsOnEntry().forEach((duration, keywords) ->
                    extraCopy.grantKeywordsOnEntry(keywords, duration));
            PendingMayAbility extraPrompt = hasTargets(extraCopy)
                    ? new PendingMayAbility(
                            extraCopy.getCard(),
                            extraCopy.getControllerId(),
                            List.of(new CopySpellRetargetEffect()),
                            GameText.builder()
                                    .text("Choose new targets for the additional copy of ")
                                    .ref(FaceDownVisibility.ref(gameData, extraCopy))
                                    .text("?")
                                    .build(),
                            extraCopyCard.getId())
                    : null;
            addCopiesToStack(gameData, extraCopy, false, extraPrompt);
        }
    }

    private void stageCopy(GameData gameData, StackEntry copyEntry, PendingMayAbility retargetPrompt) {
        gameData.stagedCopies.add(copyEntry);
        int index = 0;
        while (index < gameData.pendingMayAbilities.size()
                && awaitsStagedCopy(gameData, gameData.pendingMayAbilities.get(index))) {
            index++;
        }
        gameData.pendingMayAbilities.add(index, retargetPrompt);
    }

    private static boolean awaitsStagedCopy(GameData gameData, PendingMayAbility pending) {
        synchronized (gameData.stagedCopies) {
            for (StackEntry staged : gameData.stagedCopies) {
                if (awaitsDecisionFor(pending, staged.getTargetableId())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean awaitsDecisionFor(PendingMayAbility pending, UUID copyId) {
        for (CardEffect effect : pending.effects()) {
            if ((effect instanceof CopySpellRetargetEffect || effect instanceof CopyAbilityRetargetEffect)
                    && copyId.equals(pending.targetCardId())) {
                return true;
            }
            if (effect instanceof PsychicBattleRetargetEffect retarget && copyId.equals(retarget.spellCardId())) {
                return true;
            }
        }
        return false;
    }

    /** The staged (not yet on the stack) spell or ability copy with this id, or {@code null}. */
    public static StackEntry findStagedCopy(GameData gameData, UUID copyId) {
        synchronized (gameData.stagedCopies) {
            for (StackEntry staged : gameData.stagedCopies) {
                if (staged.isIdentifiedBy(copyId)) {
                    return staged;
                }
            }
        }
        return null;
    }

    /** The staged copy with this id, otherwise the stack entry with this targetable id, or {@code null}. */
    public static StackEntry findStagedOrStackEntry(GameData gameData, UUID id) {
        StackEntry staged = findStagedCopy(gameData, id);
        if (staged != null) {
            return staged;
        }
        synchronized (gameData.stack) {
            for (StackEntry entry : gameData.stack) {
                if (entry.isIdentifiedBy(id)) {
                    return entry;
                }
            }
        }
        return null;
    }

    /** Whether this entry is a spell or ability copy still waiting off the stack for its new targets. */
    public static boolean isStagedCopy(GameData gameData, StackEntry entry) {
        synchronized (gameData.stagedCopies) {
            return gameData.stagedCopies.stream().anyMatch(staged -> staged == entry);
        }
    }

    /**
     * Puts staged spell and ability copies whose targets are decided onto the stack, in creation order,
     * stopping at the first copy whose prompt or per-target choice is still pending. Each copy enters the
     * stack once, with its final targets (CR 707.10c); only then do "whenever you copy a spell" triggers and
     * the becomes-the-target triggers of its final targets (such as ward, CR 702.21a) happen. Those abilities, and
     * any other that triggers while copies are staged, wait until the last copy is committed and then go on the
     * stack together above every copy, as no player receives priority in between (CR 603.3,
     * {@link GameData#holdsTriggersForCopies}). Called from the input-completion epilogue, so every way a retarget
     * decision can end commits through here.
     */
    public void commitDecidedStagedCopies(GameData gameData) {
        gameData.inCopyBatch(() -> commitDecidedCopies(gameData));
    }

    private void commitDecidedCopies(GameData gameData) {
        while (!gameData.stagedCopies.isEmpty()) {
            StackEntry next = gameData.stagedCopies.getFirst();
            UUID copyId = next.getTargetableId();
            boolean undecided = gameData.pendingMayAbilities.stream()
                    .anyMatch(pending -> awaitsDecisionFor(pending, copyId));
            if (undecided) {
                return;
            }
            gameData.stagedCopies.removeFirst();
            gameData.stack.add(next);
            if (targetTriggers != null) {
                gameData.rulesEvents.separately(() -> gameData.rulesEvents.emit(new SpellEvent.Copied(next, next.getControllerId())));
                checkBecomesTarget(gameData, next);
            }
        }
    }

    /**
     * A copy put onto the stack has its targets (CR 707.10), so each becomes the target of it. What an ability is about
     * without targeting is no target.
     */
    private void checkBecomesTarget(GameData gameData, StackEntry copy) {
        if (copy.isNonTargeting() || copy.getTargetId() == null && copy.getTargetIds().isEmpty()) {
            return;
        }
        if (StackEntryType.ABILITIES.contains(copy.getEntryType())) {
            targetTriggers.checkBecomesTargetOfAbilityTriggers(gameData, copy);
        } else {
            targetTriggers.checkBecomesTargetOfSpellTriggers(gameData, copy);
        }
    }

    /**
     * Copies a spell just cast from a graveyard. When the resolving spell still has other cards to
     * cast with copies pending (Finale of Promise: "copy each of those spells"), the copies wait
     * until the last of them has been cast or declined, so they end up above every original.
     */
    public void copyGraveyardCastSpell(GameData gameData, StackEntry original, Card cardToCast,
                                       UUID controllerId, int requestedCopies) {
        if (requestedCopies > 0) {
            gameData.deferredGraveyardCastCopies.add(
                    new DeferredSpellCopy(original, cardToCast, controllerId, requestedCopies));
        }
        flushDeferredGraveyardCastCopies(gameData);
    }

    private static boolean castsFromGraveyardWithCopies(CardEffect effect) {
        if (effect instanceof ConditionalReplacementEffect replacement) {
            return castsFromGraveyardWithCopies(replacement.upgradedEffect())
                    || castsFromGraveyardWithCopies(replacement.baseEffect());
        }
        return effect instanceof CastCardEffect cast && cast.copies() > 0;
    }

    /** Creates the held-back copies once no further graveyard cast with copies is pending. */
    public void flushDeferredGraveyardCastCopies(GameData gameData) {
        if (gameData.deferredGraveyardCastCopies.isEmpty()) {
            return;
        }
        boolean moreCastsPending = gameData.pendingMayAbilities.stream().anyMatch(pending ->
                pending.effects().stream().anyMatch(CopySupport::castsFromGraveyardWithCopies));
        StackEntry parked = gameData.pendingEffectResolutionEntry;
        if (!moreCastsPending && parked != null) {
            List<CardEffect> parkedEffects = parked.getEffectsToResolve();
            moreCastsPending = parkedEffects.subList(
                    Math.min(gameData.pendingEffectResolutionIndex, parkedEffects.size()), parkedEffects.size())
                    .stream().anyMatch(CopySupport::castsFromGraveyardWithCopies);
        }
        if (moreCastsPending) {
            return;
        }
        List<DeferredSpellCopy> deferred = new ArrayList<>(gameData.deferredGraveyardCastCopies);
        gameData.deferredGraveyardCastCopies.clear();
        gameData.inCopyBatch(() -> createDeferredGraveyardCastCopies(gameData, deferred));
    }

    private void createDeferredGraveyardCastCopies(GameData gameData, List<DeferredSpellCopy> deferred) {
        for (DeferredSpellCopy pending : deferred) {
            int copyCount = adjustedSpellCopyCount(gameData, pending.controllerId(), pending.requestedCopies());
            for (int i = 0; i < copyCount; i++) {
                Card copyCard = createCopyCard(pending.cardToCast());
                StackEntry copyEntry = createCopyStackEntry(
                        pending.original(), copyCard, pending.controllerId(), pending.original().getTargetId());
                addCopyToStack(gameData, copyEntry, false, copyEntry.getTargetId() == null ? null
                        : new PendingMayAbility(
                                pending.cardToCast(), pending.controllerId(), List.of(new CopySpellRetargetEffect()),
                                GameText.builder()
                                        .text("Choose new targets for the copy of ")
                                        .ref(FaceDownVisibility.ref(gameData, pending.cardToCast()))
                                        .text("?")
                                        .build(),
                                copyCard.getId()));
            }
        }
    }

    /** Adjusts a counted spell-copy event for active global spell-copy replacements. */
    public int adjustedSpellCopyCount(GameData gameData, UUID copyControllerId, int requestedCopies) {
        if (requestedCopies <= 0 || gameQueryService == null) {
            return requestedCopies;
        }
        return requestedCopies + gameQueryService.countAdditionalSpellCopies(gameData, copyControllerId);
    }

    private static boolean isSpellCopy(StackEntry entry) {
        return entry != null && entry.isCopy()
                && entry.getEntryType() != StackEntryType.ACTIVATED_ABILITY
                && entry.getEntryType() != StackEntryType.TRIGGERED_ABILITY;
    }

    private static boolean hasTargets(StackEntry entry) {
        return entry.getTargetId() != null
                || !entry.getTargetIds().isEmpty()
                || !entry.getTargetCardIds().isEmpty();
    }

    public StackEntry createCopyStackEntry(StackEntry source, Card copyCard, UUID controllerId, UUID targetId) {
        return createCopyStackEntry(source, copyCard, controllerId, targetId, source.getTargetZone(),
                source.getTargetCardIds() != null ? new ArrayList<>(source.getTargetCardIds()) : null);
    }

    public StackEntry createCopyStackEntry(StackEntry source, Card copyCard, UUID controllerId,
                                            UUID targetId, Zone targetZone) {
        List<UUID> targetCardIds = targetZone == Zone.GRAVEYARD && targetId != null
                ? List.of(targetId) : List.of();
        return createCopyStackEntry(source, copyCard, controllerId, targetId, targetZone, targetCardIds);
    }

    /**
     * Creates a copy whose divided-damage assignments and target ids are replaced by the given ones, for copies
     * that retarget every damage portion onto a single new permanent.
     */
    public StackEntry createCopyStackEntry(StackEntry source, Card copyCard, UUID controllerId, UUID targetId,
                                            Map<UUID, Integer> damageAssignments, List<UUID> targetIds) {
        return createCopyStackEntry(source, copyCard, controllerId, targetId, source.getTargetZone(),
                List.of(), damageAssignments, targetIds);
    }

    /**
     * The effects a copy of {@code source} has: a spell's without the text changes made to it, which aren't copiable
     * values (CR 707.2). An ability was created with the text it has, so its copy keeps that.
     */
    private static List<CardEffect> copiedEffects(StackEntry source) {
        List<CardEffect> effects = new ArrayList<>(source.getEffectsToResolve());
        if (source.getEntryType() != StackEntryType.ACTIVATED_ABILITY
                && source.getEntryType() != StackEntryType.TRIGGERED_ABILITY) {
            effects.replaceAll(TextChangedEffects::printed);
        }
        return effects;
    }

    private StackEntry createCopyStackEntry(StackEntry source, Card copyCard, UUID controllerId,
                                             UUID targetId, Zone targetZone, List<UUID> targetCardIds) {
        return createCopyStackEntry(source, copyCard, controllerId, targetId, targetZone, targetCardIds,
                source.getDamageAssignments(),
                source.getTargetIds() != null ? new ArrayList<>(source.getTargetIds()) : null);
    }

    private StackEntry createCopyStackEntry(StackEntry source, Card copyCard, UUID controllerId,
                                             UUID targetId, Zone targetZone, List<UUID> targetCardIds,
                                             Map<UUID, Integer> damageAssignments, List<UUID> sourceTargetIds) {
        StackEntry copy = StackEntry.derivedFrom(source, copyCard,
                controllerId,
                "Copy of " + source.getDescription(),
                copiedEffects(source),
                (copyCard != null && copyCard.hasKeyword(Keyword.CONVERGE)) || source.isXValueSetByCastTrigger()
                        ? 0 : source.getXValue(),
                targetId,
                source.getSourcePermanentId(),
                damageAssignments,
                targetZone,
                targetCardIds,
                // The parts of a division are the copy's targets as they are the original's.
                source.isTargetIdsFromAssignments() ? null : sourceTargetIds
        );
        if (isPermanentSpell(source) && hasBackFaceUp(source) && copyCard.hasOtherCardFace()) {
            // The copy of a spell with its back face up is created with its back face up (CR 707.10g).
            copy.setCastTransformed(true);
            copy.setCastCard(copyCard.createRuntimeCopyWithFace(copyCard.getBackFaceCard()));
        } else if (source.getTargetingCard() != source.getCard()) {
            copy.setCastCard(copyCard.createRuntimeCopyWithFace(source.getTargetingCard()));
        }
        copy.setCopy(true);
        // A copy of an Adventure or Omen spell is one too (CR 716.3c, 721.3c).
        copy.setCastWithAdventure(source.isCastWithAdventure());
        copy.setCastWithOmen(source.isCastWithOmen());
        copy.copyCardStaysFrom(source);
        if (source.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                || source.getEntryType() == StackEntryType.TRIGGERED_ABILITY) {
            // A copy of an ability is another instance of it, about the same trigger event (CR 707.10), with the
            // division its original announced, also no target at all.
            copy.copyTriggerEventFrom(source);
            if (source.isDivisionAnnounced()) {
                copy.announceDamageAssignments(damageAssignments);
            }
        }
        copy.setSourcePermanentSnapshot(source.getSourcePermanentSnapshot() == null
                ? null : new com.github.laxika.magicalvibes.model.Permanent(source.getSourcePermanentSnapshot()));
        copy.setSourcePlanarObject(source.getSourcePlanarObject() == null ? null : source.getSourcePlanarObject().copy());
        // CR 707.10: a copy refers to the objects used to pay the original's costs (e.g. a sacrificed permanent).
        copy.setSacrificedPermanentSnapshot(source.getSacrificedPermanentSnapshot() == null
                ? null : new com.github.laxika.magicalvibes.model.Permanent(source.getSacrificedPermanentSnapshot()));
        copy.setSacrificedColorCount(source.getSacrificedColorCount());
        copy.setSacrificedPower(source.getSacrificedPower());
        copy.setSacrificedToughness(source.getSacrificedToughness());
        copy.setSacrificedCard(source.getSacrificedCard());
        copy.setSacrificedCardId(source.getSacrificedCardId());
        copy.setSacrificedCardSnapshot(source.getSacrificedCardSnapshot());
        copy.setSacrificedCardIds(source.getSacrificedCardIds());
        copy.setSacrificedCardGraveyardVersions(source.getSacrificedCardGraveyardVersions());
        copy.setSacrificedAttachedEquipmentIds(source.getSacrificedAttachedEquipmentIds());
        // ... the cards discarded, exiled, milled or revealed for them.
        copy.setDiscardedCardSnapshot(source.getDiscardedCardSnapshot());
        copy.setExiledCostCardId(source.getExiledCostCardId());
        copy.setExiledCostCardSnapshot(source.getExiledCostCardSnapshot());
        copy.setActivatedAbilityExiledCardIds(source.getActivatedAbilityExiledCardIds());
        copy.setActivatedAbilityExiledCards(source.getActivatedAbilityExiledCards());
        copy.setCardsMilledAsActivationCost(source.getCardsMilledAsActivationCost());
        copy.setDelvedCardIds(source.getDelvedCardIds());
        copy.setDelvedCards(source.getDelvedCards());
        copy.setRevealedPowerCostCard(source.getRevealedPowerCostCard());
        copy.setRevealedPowerCostCardLastKnownPower(source.getRevealedPowerCostCardLastKnownPower());
        // ... and the permanents its costs tapped or exiled ("the creature tapped to pay this spell's additional cost").
        copy.setChosenCostPermanentIds(source.getChosenCostPermanentIds());
        copy.setChosenCostPermanentSnapshots(source.getChosenCostPermanentSnapshots());
        // ... the creatures that convoked it and the permanent chosen for it, how its targets were chosen (their filter,
        // their groups' sizes, none at all), and the object that deals its damage.
        copy.setConvokeCreatureIds(source.getConvokeCreatureIds());
        copy.setChosenPermanentId(source.getChosenPermanentId());
        copy.setChosenPermanentPowerAtLastKnown(source.getChosenPermanentPowerAtLastKnown());
        copy.setChosenPermanentToughnessAtLastKnown(source.getChosenPermanentToughnessAtLastKnown());
        copy.setChosenPermanentStationPowerBonusAtLastKnown(source.getChosenPermanentStationPowerBonusAtLastKnown());
        copy.setTriggeringPermanentPowerAtTrigger(source.getTriggeringPermanentPowerAtTrigger());
        // ... the creature type and the number of modes chosen as it was cast.
        copy.setChosenSubtype(source.getChosenSubtype());
        copy.setModalModeCount(source.getModalModeCount());
        copy.setTargetFilter(source.getTargetFilter());
        copy.setTargetGroupSizes(List.copyOf(source.getTargetGroupSizes()));
        copy.setPrimaryTargetStoredSeparately(source.isPrimaryTargetStoredSeparately());
        copy.setMultiTargetConstraint(source.getMultiTargetConstraint());
        copy.getTargetControllersAtCast().putAll(source.getTargetControllersAtCast());
        copy.setSharedTargetsAllowed(source.isSharedTargetsAllowed());
        if (targetCardIds != null && targetCardIds.equals(source.getTargetCardIds())) {
            copy.setTargetCardIdsByEffect(source.getTargetCardIdsByEffect());
            copy.setTargetCardGroupSizes(List.copyOf(source.getTargetCardGroupSizes()));
        }
        copy.setNonTargeting(source.isNonTargeting());
        copy.setDamageSourceCard(source.getDamageSourceCard());
        copy.setKicked(source.isKicked());
        copy.setGiftPromised(source.isGiftPromised());
        copy.setAlternativeCost(source.getAlternativeCost());
        copy.setGrantedAlternativeCost(source.isGrantedAlternativeCost());
        // Which alternative cost was paid (CR 707.10), and what was recorded as it was.
        copy.setEvoked(source.isEvoked());
        copy.setProwl(source.isProwl());
        copy.setSpectacle(source.isSpectacle());
        copy.setMadness(source.isMadness());
        copy.setOverloaded(source.isOverloaded());
        copy.setCastWithWarp(source.isCastWithWarp());
        copy.setWebSlingingReturnedCreatureManaValue(source.getWebSlingingReturnedCreatureManaValue());
        if (source.isSneak()) {
            // The permanent enters tapped and attacking what the creature returned for the original attacked
            // (CR 702.190b).
            copy.setSneak(true);
            copy.setEntersTapped(true);
            copy.setAttackedTargetId(source.getAttackedTargetId());
        }
        copy.setCastForForetell(source.isCastForForetell());
        copy.setForetellControllerTurnsAtExile(source.getForetellControllerTurnsAtExile());
        copy.setForetellTurnsTakenAtExile(source.getForetellTurnsTakenAtExile());
        copy.setBuyback(source.isBuyback());
        copy.setCasualtyCostPaid(source.isCasualtyCostPaid());
        copy.setWaterbendCostPaid(source.isWaterbendCostPaid());
        copy.setRepeatedAdditionalCosts(source.getRepeatedAdditionalCosts());
        copy.setRevealCardFromHandCostPaid(source.isRevealCardFromHandCostPaid());
        copy.setCollectEvidenceCostPaid(source.isCollectEvidenceCostPaid());
        copy.setTeamworkCostPaid(source.isTeamworkCostPaid());
        copy.setPutCounterCostPaid(source.isPutCounterCostPaid());
        // ... with what a behold cost beheld and the creature type it named, which the copy's effects read.
        copy.setBeholdCostPaid(source.isBeholdCostPaid());
        copy.setBeheldCard(source.getBeheldCard());
        copy.setBeheldCardOwnerId(source.getBeheldCardOwnerId());
        copy.setBeheldCardExileEntryVersion(source.getBeheldCardExileEntryVersion());
        copy.setBeholdChosenSubtype(source.getBeholdChosenSubtype());
        copy.setBeholdPower(source.getBeholdPower());
        copy.setBeholdPermanentId(source.getBeholdPermanentId());
        copy.setBeholdCardId(source.getBeholdCardId());
        copy.setBeholdCardHandEntryVersion(source.getBeholdCardHandEntryVersion());
        copy.setAdditionalEnterCounters(source.getAdditionalEnterCounters());
        copy.setTargetFilters(source.getTargetFilters());
        copy.setOpponentChosenTargetPlayerId(source.getOpponentChosenTargetPlayerId());
        // Keywords the spell has through its own text (spliced cards, kicker-granted keywords) are
        // copied with it. Split second from mana or a casting permission is an effect on the original
        // spell, which a copy does not share (CR 707.2).
        source.getGrantedKeywordsWhileOnStack().stream()
                .filter(keyword -> keyword != Keyword.SPLIT_SECOND)
                .forEach(copy.getGrantedKeywordsWhileOnStack()::add);
        return copy;
    }

    public Card createCopyCard(Card original) {
        return createCopyCard(original, false);
    }

    /**
     * A copy of the card {@code original} to be cast (CR 707.12): {@link #createCopyCard(Card)}, keeping a modal
     * double-faced card's back face and an Adventure or Omen (CR 716.2b, 721.2b), as its caster chooses the face the
     * copy is cast as (CR 712.8b, 716.3, 721.3).
     */
    public Card createCardCopyToCast(Card original) {
        Card copy = createCopyCard(original, false);
        copy.copyInsetFrameFrom(original);
        if (original.isModalDoubleFaced() && original.getBackFaceCard() != null) {
            copy.setBackFaceCard(original.getBackFaceCard());
            copy.setModalDoubleFaced(true);
        }
        return copy;
    }

    /**
     * A new card with the copiable values of {@code spell}. Those of a face-down spell are only the characteristics
     * listed for it (CR 707.2, 708.2), so the copy is a nameless 2/2, with ward {2} for disguise (CR 702.168a). A
     * double-faced permanent spell gives both faces (CR 707.10g): the copy's front face, with the copy of the back face
     * as its back face, whichever {@code spell} has up; {@link #createCopyStackEntry} puts it on the stack with the same
     * face up. A permanent spell's Adventure, Omen or prepare spell is copied too (CR 716.2b, 721.2b, 723.2b).
     */
    public Card createCopyCard(StackEntry spell) {
        if (!spell.isCastFaceDown()) {
            return isPermanentSpell(spell) ? createPermanentSpellCopyCard(spell) : createCopyCard(spell.getCard());
        }
        Card copy = createCopyCard(CastingPermissionService.faceDownSpellCharacteristics(spell.getCard()));
        copy.setKeywords(EnumSet.noneOf(Keyword.class));
        return spell.isCastWithDisguise() ? PermanentCopierService.withWardTwo(copy) : copy;
    }

    private Card createPermanentSpellCopyCard(StackEntry spell) {
        Card physical = spell.getPhysicalCard();
        if (!physical.hasOtherCardFace() || physical.isFlipCard()) {
            Card copy = createCopyCard(spell.getCard());
            copy.copyInsetFrameFrom(spell.getCard());
            return copy;
        }
        boolean backFaceUp = hasBackFaceUp(spell);
        Card copy = createCopyCard(backFaceUp ? physical : spell.getCard());
        copy.setBackFaceCard(createCopyCard(backFaceUp && physical.getBackFaceCard().hasName(spell.getCard().getName())
                ? spell.getCard() : physical.getBackFaceCard()));
        copy.setModalDoubleFaced(physical.isModalDoubleFaced());
        return copy;
    }

    private static boolean isPermanentSpell(StackEntry spell) {
        return switch (spell.getEntryType()) {
            case CREATURE_SPELL, ENCHANTMENT_SPELL, ARTIFACT_SPELL, PLANESWALKER_SPELL, BATTLE_SPELL -> true;
            case TRIGGERED_ABILITY, ACTIVATED_ABILITY, INSTANT_SPELL, SORCERY_SPELL -> false;
        };
    }

    /** Whether {@code spell} was put on the stack with its back face up (CR 712.8a, 712.8c). */
    private static boolean hasBackFaceUp(StackEntry spell) {
        return spell.isCastTransformed() || spell.isCastWithDisturb();
    }

    /** {@link #createCopyCard(StackEntry)} as a token, each of its faces. */
    public Card createTokenCopyCard(StackEntry spell) {
        Card copy = createCopyCard(spell);
        copy.setToken(true);
        if (copy.hasOtherCardFace()) {
            copy.getBackFaceCard().setToken(true);
        }
        return copy;
    }

    public Card createTokenCopyCard(Card original) {
        Card copy = createCopyCard(original, false);
        copy.setToken(true);
        if (copy.isFlipCard()) {
            copy.getBackFaceCard().setToken(true);
        }
        return copy;
    }

    public Card createCopyCardWithoutEpic(Card original) {
        return createCopyCard(original, true);
    }

    public void checkSpellCopyTriggers(GameData gameData, StackEntry copyEntry) {
        if (targetTriggers == null || copyEntry == null || !copyEntry.isCopy()) return;
        if (copyEntry.getEntryType() != StackEntryType.INSTANT_SPELL
                && copyEntry.getEntryType() != StackEntryType.SORCERY_SPELL) {
            return;
        }
        gameData.rulesEvents.separately(() -> gameData.rulesEvents.emit(new SpellEvent.Copied(copyEntry, copyEntry.getControllerId())));
    }

    /**
     * A new card with the copiable values of {@code original} (CR 707.2). A copy of a split card
     * keeps its halves and its combined mana value, a copy of a flip card its flipped half.
     */
    private Card createCopyCard(Card original, boolean withoutEpic) {
        Card copy = new Card();

        copy.setName(original.getName());
        copy.setType(original.getType());
        copy.setManaCost(original.getManaCost());
        copy.setCombinedManaValue(original.getCombinedManaValue());
        copy.setSplitHalves(original.getSplitHalves());
        copy.setColor(original.getColor());
        copy.setColors(original.getColors());
        copy.setAdditionalTypes(original.getAdditionalTypes());
        copy.setSupertypes(original.getSupertypes());
        copy.setSubtypes(original.getSubtypes());
        copy.setCardText(original.getCardText());
        copy.setPower(original.getPower());
        copy.setToughness(original.getToughness());
        copy.copyRoomDoorsFrom(original);
        Set<Keyword> copiedKeywords = original.getKeywords().isEmpty()
                ? EnumSet.noneOf(Keyword.class)
                : EnumSet.copyOf(original.getKeywords());
        if (withoutEpic) {
            copiedKeywords.remove(Keyword.EPIC);
        }
        copy.setKeywords(copiedKeywords);
        copy.copyMorphFrom(original);
        copy.setLoyalty(original.getLoyalty());
        copy.setXColorRestrictions(original.getXColorRestrictions());
        copy.setSpellCastTimingRestriction(original.getSpellCastTimingRestriction());
        if (original.getXValueCap() != null) {
            copy.setXValueCap(original.getXValueCap());
        }

        copy.addCastingCostsAndSpellEffectsFrom(original, effect -> !withoutEpic || !(effect instanceof EpicEffect));
        copy.addStaticAbilitiesFrom(original, effect -> !withoutEpic || !(effect instanceof EpicEffect));
        for (TriggeredAbility ability : original.getTriggeredAbilities()) {
            if (!withoutEpic || ability.effects().stream().noneMatch(reg -> reg.effect() instanceof EpicEffect)) {
                copy.addTriggeredAbility(ability);
            }
        }

        copy.copyTargetingFrom(original);
        if (original.isFlipCard()) {
            copy.setFlippedHalf(createCopyCard(original.getBackFaceCard(), withoutEpic));
        }
        // "Cast only from your graveyard" is part of the copiable ability that stops the copy
        // from being cast from any other zone (Haakon, Stromgald Scourge).
        if (original.isCastOnlyFromGraveyard()) {
            original.getCastingOption(GraveyardCast.class).ifPresent(copy::addCastingOption);
        }
        for (var ability : original.getActivatedAbilities(Zone.BATTLEFIELD)) {
            copy.addActivatedAbility(ability);
        }

        return copy;
    }
}
