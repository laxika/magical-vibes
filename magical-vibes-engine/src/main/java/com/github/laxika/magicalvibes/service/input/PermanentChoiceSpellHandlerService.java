package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastSupport;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileCastTargetSupport;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.CopySupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PsychicBattleSupport;
import com.github.laxika.magicalvibes.service.spell.SpellCastFinalizer;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostAnnouncementSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastTargetSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.CastOfferRounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Handles permanent choice contexts related to spell casting from non-hand zones
 * and spell retargeting.
 *
 * <p>Covers retargeting spells on the stack, and casting spells from the library,
 * exile, or graveyard that require a permanent/player target.
 */
@Slf4j
@Service
public class PermanentChoiceSpellHandlerService {
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final SpellCastFinalizer spellCastFinalizer;
    private final TargetTriggers targetTriggers;
    private final PlayerInputService playerInputService;
    // @Lazy breaks the cycle: PermanentChoiceSpellHandlerService → ExileFreeCastQueueSupport →
    // PlayerInputService → InteractionHandlerRegistry → ImprovisationCapstoneCastChoiceInteractionHandler
    // → ExileFreeCastQueueSupport.
    private final ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    private final ExileCastTargetSupport exileCastTargetSupport;
    private final InputCompletionService inputCompletionService;
    private final PsychicBattleSupport psychicBattleSupport;
    private final SpellCastingService spellCastingService;
    private final CastSessionService castSessionService;
    private final TargetLegalityService targetLegalityService;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostIncreaseSupport
            freeCastCostIncreaseSupport;
    @Autowired
    @Lazy
    private FreeCastTargetSupport freeCastTargetSupport;

    public PermanentChoiceSpellHandlerService(GameQueryService gameQueryService,
                                              GameLogService gameLogService,
                                              SpellCastFinalizer spellCastFinalizer,
                                              TargetTriggers targetTriggers,
                                              PlayerInputService playerInputService,
                                              @Lazy ExileFreeCastQueueSupport exileFreeCastQueueSupport,
                                              ExileCastTargetSupport exileCastTargetSupport,
                                              @Lazy InputCompletionService inputCompletionService,
                                              PsychicBattleSupport psychicBattleSupport,
                                              @Lazy SpellCastingService spellCastingService,
                                              @Lazy CastSessionService castSessionService,
                                              TargetLegalityService targetLegalityService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.spellCastFinalizer = spellCastFinalizer;
        this.targetTriggers = targetTriggers;
        this.playerInputService = playerInputService;
        this.exileFreeCastQueueSupport = exileFreeCastQueueSupport;
        this.exileCastTargetSupport = exileCastTargetSupport;
        this.inputCompletionService = inputCompletionService;
        this.psychicBattleSupport = psychicBattleSupport;
        this.spellCastingService = spellCastingService;
        this.castSessionService = castSessionService;
        this.targetLegalityService = targetLegalityService;
    }

    public void handleSpellRetarget(GameData gameData, UUID permanentId, PermanentChoiceContext.SpellRetarget retarget) {
        // A spell copy choosing its new targets is not on the stack yet (CR 707.10c).
        StackEntry targetSpell = CopySupport.findStagedOrStackEntry(gameData, retarget.spellCardId());
        if (targetSpell == null) {
            log.info("Game {} - Target spell no longer on stack for retarget", gameData.id);
        } else {
            if (retarget.chooseEachTarget() && retarget.targetIndex() != null) {
                List<UUID> currentTargets = psychicBattleSupport.targetIds(targetSpell);
                if (retarget.targetIndex() < currentTargets.size()
                        && currentTargets.get(retarget.targetIndex()).equals(permanentId)) {
                    if (!psychicBattleSupport.beginEachTargetChoice(gameData, targetSpell, retarget.chooserId(),
                            retarget.targetIndex() + 1, retarget.startTargets())) {
                        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                    }
                    return;
                }
            }
            if (retarget.replacementTargets() != null) {
                List<UUID> replacements = new ArrayList<>(retarget.replacementTargets());
                replacements.add(permanentId);
                int targetCount = targetSpell.getDeclaredTargetIds().size();
                if (replacements.size() < targetCount) {
                    List<UUID> candidates = psychicBattleSupport.collectAllChangeAlternatives(
                            gameData, targetSpell, replacements);
                    if (!candidates.isEmpty()) {
                        gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.SpellRetarget(
                                retarget.spellCardId(), replacements.size(), List.copyOf(replacements),
                                retarget.chooserId()));
                        playerInputService.beginPermanentChoice(gameData, retarget.chooserId(), candidates,
                                GameText.builder().text("Choose the next new target for ")
                                        .ref(FaceDownVisibility.ref(gameData, targetSpell)).text(".").build());
                        return;
                    }
                    inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                    return;
                }
                for (int i = 0; i < replacements.size(); i++) {
                    psychicBattleSupport.replaceTarget(targetSpell, i, replacements.get(i));
                }
            } else if (retarget.replaceAllOccurrences() && retarget.targetIndex() != null) {
                List<UUID> currentTargets = psychicBattleSupport.targetIds(targetSpell);
                UUID oldTarget = currentTargets.get(retarget.targetIndex());
                for (int i = 0; i < currentTargets.size(); i++) {
                    if (oldTarget.equals(currentTargets.get(i))) {
                        psychicBattleSupport.replaceTarget(targetSpell, i, permanentId);
                    }
                }
            } else if (retarget.targetIndex() != null) {
                psychicBattleSupport.replaceTarget(targetSpell, retarget.targetIndex(), permanentId);
            } else {
                UUID previousTargetId = targetSpell.getTargetId();
                targetSpell.setTargetId(permanentId);
                // A spell with declared target groups also keeps the target in its flat target list.
                targetSpell.replaceTargetReferences(previousTargetId, permanentId);
                if (targetSpell.getTargetCardIds() != null && !targetSpell.getTargetCardIds().isEmpty()
                        && (targetSpell.getTargetZone() == Zone.GRAVEYARD
                        || targetSpell.getTargetCardIds().contains(previousTargetId))) {
                    targetSpell.setTargetCardIds(List.of(permanentId));
                }
            }
            GameText.ObjectRef spell = FaceDownVisibility.ref(gameData, targetSpell);
            GameText spellName = targetSpell.isCopy() ? GameText.builder().text("Copy of ").ref(spell).build()
                    : GameText.of(spell);
            GameText targetName = getTargetDisplayName(gameData, permanentId);
            gameLogService.append(gameData, GameLog.builder().text(spellName).text(" now targets ").text(targetName)
                    .text(".").build());
            log.info("Game {} - {} retargeted to {}", gameData.id, spellName, targetName);

            // Check becomes-target triggers for the new target (e.g. Livewire Lash). A spell or ability copy
            // still choosing its targets makes them targets only when CopySupport.commitDecidedStagedCopies
            // puts it onto the stack with all of them decided (CR 707.10c).
            fireBecomesTargetTriggersUnlessStaged(gameData, targetSpell);
            if (gameData.interaction.isAwaitingInput()) return;
            if (retarget.chooseEachTarget() && retarget.targetIndex() != null
                    && psychicBattleSupport.beginEachTargetChoice(gameData, targetSpell, retarget.chooserId(),
                    retarget.targetIndex() + 1, retarget.startTargets())) {
                return;
            }
        }

        // Resume any remaining effects on the retargeting spell/ability that were paused for this
        // async retarget (e.g. Wild Ricochet's "Then copy that spell" after retargeting the original).
        // For flows with nothing left to resolve this is a no-op that falls through to auto-pass.
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    public void handlePsychicBattleRetarget(GameData gameData, UUID permanentId,
                                             PermanentChoiceContext.PsychicBattleRetarget retarget) {
        StackEntry targetSpell = psychicBattleSupport.findTargetEntry(gameData, retarget.spellCardId());
        if (targetSpell == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        psychicBattleSupport.replaceTarget(targetSpell, retarget.targetIndex(), permanentId);
        gameLogService.append(gameData, GameLog.builder().ref(FaceDownVisibility.ref(gameData, targetSpell))
                .text(" now targets ").text(getTargetDisplayName(gameData, permanentId)).text(".").build());

        boolean nextChoiceQueued = psychicBattleSupport.queueNextChoice(
                gameData, retarget.sourceCard(), retarget.controllerId(),
                retarget.spellCardId(), retarget.targetIndex() + 1, retarget.startTargets());

        fireBecomesTargetTriggersUnlessStaged(gameData, targetSpell);
        if (gameData.interaction.isAwaitingInput()) {
            return;
        }
        if (nextChoiceQueued) {
            playerInputService.processNextMayAbility(gameData);
        } else {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        }
    }

    private void fireBecomesTargetTriggersUnlessStaged(GameData gameData, StackEntry retargeted) {
        if (CopySupport.isStagedCopy(gameData, retargeted)) {
            return;
        }
        if (retargeted.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                || retargeted.getEntryType() == StackEntryType.TRIGGERED_ABILITY) {
            targetTriggers.checkBecomesTargetOfAbilityTriggers(gameData, retargeted);
        } else {
            targetTriggers.checkBecomesTargetOfSpellTriggers(gameData, retargeted);
        }
    }

    /**
     * Completes the target choice of a spell an effect casts that takes more than one target, with every target
     * chosen ({@link FreeCastTargetSupport}): the cast's own target choice is completed with the whole list.
     */
    public void completeFreeCastTargets(GameData gameData, PermanentChoiceContext.FreeCastTargets targets) {
        switch (targets.castChoice()) {
            case PermanentChoiceContext.ExileCastSpellTarget ect -> {
                if (!gameData.freeCastTargetsChosenBeforePayment.contains(ect.cardToCast().getId())
                        && !freeCastTargetsLegal(gameData, ect.cardToCast(), targets)) {
                    abandonExileCastTargets(gameData, ect);
                    return;
                }
                completeExileCast(gameData, ect, targets.chosenTargets(), targets.groupSizes(), targets, null);
            }
            case PermanentChoiceContext.CastStepTargets cst ->
                    castSessionService.answerTargets(gameData, targets.chosenTargets(), false, cst);
            default -> throw new IllegalStateException("Not a free-cast target choice: " + targets.castChoice());
        }
    }

    /** Takes the next target of a free cast that takes more than one, chosen one at a time. */
    public void handleFreeCastTarget(GameData gameData, UUID targetId, PermanentChoiceContext.FreeCastTargets targets) {
        freeCastTargetSupport.answerTarget(gameData, targetId, targets);
    }

    /** Whether the targets chosen for a free cast are still legal together, as a hand cast's would be (CR 601.2c). */
    private boolean freeCastTargetsLegal(GameData gameData, Card spellCard,
                                         PermanentChoiceContext.FreeCastTargets targets) {
        try {
            targetLegalityService.validateMultiSpellTargets(gameData, spellCard, targets.chosenTargets(),
                    targets.controllerId(), targets.xValue(), targets.kicked(), targets.spellEffects(),
                    targets.groupSizes());
            return true;
        } catch (IllegalStateException illegal) {
            return false;
        }
    }

    public void handleExileCastSpellTarget(GameData gameData, UUID permanentId, PermanentChoiceContext.ExileCastSpellTarget ect) {
        // Multi-target spells (e.g. Echocasting Symposium: target player + target creature you control)
        // collect their targets one slot at a time, in the card's declared order.
        if (ect.cardToCast().getMaxTargets() > 1) {
            handleMultiTargetExileCast(gameData, permanentId, ect);
            return;
        }

        Permanent target = gameQueryService.findPermanentById(gameData, permanentId);
        boolean isPlayerTarget = gameData.playerIds.contains(permanentId);
        boolean isSpellTarget = isValidSpellTarget(gameData, ect.cardToCast(), ect.spellEffects(), permanentId,
                ect.controllerId(), 0);
        boolean isLegalPlayerTarget = isPlayerTarget
                && targetLegalityService.checkSpellTargeting(
                gameData, ect.cardToCast(), permanentId, null, ect.controllerId()).isEmpty();
        // A cipher copy of a graveyard-targeting spell (Midnight Recovery) targets a card in a
        // graveyard, which is neither a permanent nor a player.
        boolean isGraveyardTarget = gameQueryService.findCardInGraveyardById(gameData, permanentId) != null;
        boolean chosenBeforePayment = gameData.freeCastTargetsChosenBeforePayment.remove(ect.cardToCast().getId());

        if (chosenBeforePayment || target != null || isLegalPlayerTarget || isGraveyardTarget || isSpellTarget) {
            if (freeCastCostIncreaseSupport.askAfterTargets(gameData, ect.controllerId(), ect.cardToCast(),
                    ect.cardToCast().getId(), ect, permanentId, List.of(permanentId))) {
                return;
            }
            StackEntry entry = isGraveyardTarget
                    ? new StackEntry(
                            ect.spellType(),
                            ect.cardToCast(),
                            ect.controllerId(),
                            ect.cardToCast().getName(),
                            new ArrayList<>(ect.spellEffects()),
                            permanentId,
                            Zone.GRAVEYARD)
                    : new StackEntry(
                            ect.spellType(),
                            ect.cardToCast(),
                            ect.controllerId(),
                            ect.cardToCast().getName(),
                            new ArrayList<>(ect.spellEffects()),
                            0,
                            permanentId,
                            null,
                            null,
                            isSpellTarget ? Zone.STACK : null,
                            null,
                            null
            );
            entry.setCopy(ect.copy());
            entry.setCastCopy(ect.copy());
            entry.setPhysicalCard(ect.physicalCard());
            boolean kickedFreeCast = gameData.freeCastKickedIds.remove(ect.cardToCast().getId());
            if (ect.physicalCard() != null) {
                kickedFreeCast |= gameData.freeCastKickedIds.remove(ect.physicalCard().getId());
            }
            entry.setKicked(kickedFreeCast);
            entry.setCastWithAdventure(castsAdventure(ect));
            entry.setCastTransformed(ExileFreeCastSupport.castsTransformedBackFace(ect.physicalCard(), ect.cardToCast()));
            entry.setSourceZone(Zone.EXILE);
            var exiledEntry = gameData.findExiledCard(entry.getPhysicalCard().getId());
            if (!ect.copy()) {
                UUID exiledOwnerId = exiledEntry == null
                        ? entry.getPhysicalCard().getOwnerId() : exiledEntry.ownerId();
                if (exiledOwnerId == null) {
                    exiledOwnerId = gameData.startingDeckCardIds.entrySet().stream()
                            .filter(owned -> owned.getValue().contains(entry.getPhysicalCard().getId()))
                            .map(java.util.Map.Entry::getKey)
                            .findFirst().orElse(null);
                }
                entry.setOwnerIdOverride(exiledOwnerId);
            }
            entry.setExileInsteadOfGraveyard(gameData.endExileInsteadOfGraveyard(ect.cardToCast().getId()));
            if (gameData.spellsGrantedHasteOnEntry.remove(ect.cardToCast().getId())) {
                entry.getGrantedKeywordsOnEntry().add(Keyword.HASTE);
            }
            entry.setSuspendHasteOnEntry(gameData.spellsGrantedSuspendHasteOnEntry.remove(ect.cardToCast().getId()));
            if (exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(gameData, entry)) return;
            gameData.removeFromExile(entry.getPhysicalCard().getId());
            CastOfferRounds.cast(gameData, entry);
            gameData.stack.add(entry);

            GameText targetName = getTargetDisplayName(gameData, permanentId);
            spellCastFinalizer.becomesCast(gameData, SpellCastFinalizer.BecomesCast.of(entry, Zone.EXILE)
                    .exiledFrom(exiledEntry)
                    .logged(GameLog.builder().card(ect.cardToCast()).text(" targets ").text(targetName)
                            .text(" (Knowledge Pool).").build()));
            markCopyRiderCast(gameData, entry);
        } else {
            gameData.spellsGrantedHasteOnEntry.remove(ect.cardToCast().getId());
            gameData.spellsGrantedSuspendHasteOnEntry.remove(ect.cardToCast().getId());
            gameLogService.append(gameData, GameLog.cardThen(ect.cardToCast(),
                    "'s target is no longer valid." + returnUncastExileCard(gameData, ect)));
            log.info("Game {} - {} cast-from-exile target no longer exists", gameData.id, ect.cardToCast().getName());
        }

        resumeAfterExileCast(gameData, ect.controllerId());
    }

    /**
     * Puts the card of a free exile cast that can't be completed back where it was cast from (CR 601.2, 734.1), the
     * offer it was accepted from no longer proposed, and returns the log's account of it: the card is still exiled,
     * unless the cast puts a card it doesn't cast into its owner's hand, and a card cast from outside the game stays
     * there. A copy, already out of exile, ceases to exist (CR 707.10a).
     */
    private String returnUncastExileCard(GameData gameData, PermanentChoiceContext.ExileCastSpellTarget ect) {
        if (ect.copy()) {
            return " The copy ceases to exist.";
        }
        if (gameData.mayPlayFromOutsideGame(ect.cardToCast().getId())) {
            gameData.spendPlayFromOutsideGame(ect.cardToCast().getId());
            return " It stays outside the game.";
        }
        UUID exiledCardId = ect.physicalCard() != null ? ect.physicalCard().getId() : ect.cardToCast().getId();
        CastOfferRounds.forget(gameData, exiledCardId);
        if (ect.putIntoHandIfNotCast() && ExileFreeCastSupport.returnExiledCardToHand(gameData, exiledCardId)) {
            return " It is put into its owner's hand.";
        }
        return " It stays exiled.";
    }

    /** Whether the exile cast {@code ect} completes casts its adventurer card as its Adventure (CR 716.3). */
    private static boolean castsAdventure(PermanentChoiceContext.ExileCastSpellTarget ect) {
        return ect.physicalCard() != null
                && ect.physicalCard().getCastingOption(com.github.laxika.magicalvibes.model.AdventureCast.class)
                .isPresent()
                && ect.physicalCard().getBackFaceCard() != null
                && ect.physicalCard().getBackFaceCard().getName().equals(ect.cardToCast().getName());
    }

    /** Takes the one target of a spell its caster announces as the engine asks ({@link CastSessionService}). */
    public void handleCastStepTarget(GameData gameData, UUID targetId,
                                     PermanentChoiceContext.CastStepTargets context) {
        castSessionService.answerTargets(gameData, List.of(targetId), true, context);
    }

    /**
     * Collects the targets of a multi-target spell cast from exile one slot at a time. Each response
     * fills the next declared target slot; while slots remain, computes the legal candidates for the
     * following slot and prompts again. Once every slot is filled the spell is put on the stack with
     * its ordered target list.
     */
    private void handleMultiTargetExileCast(GameData gameData, UUID permanentId,
                                            PermanentChoiceContext.ExileCastSpellTarget ect) {
        Card card = ect.cardToCast();
        List<UUID> chosen = new ArrayList<>(ect.chosenTargets());
        chosen.add(permanentId);

        int totalSlots = card.getMaxTargets();
        if (chosen.size() < totalSlots) {
            List<UUID> nextCandidates = gameQueryService.choosablePermanentIds(gameData,
                    exileCastTargetSupport.nextSlotCandidates(gameData, card, ect.controllerId(), chosen));
            if (nextCandidates.isEmpty() && chosen.size() < card.getMinTargets()) {
                // The full target set was pre-validated before prompting, so this only happens if a
                // remaining slot's targets vanished mid-selection.
                abandonExileCastTargets(gameData, ect);
                return;
            }

            if (!nextCandidates.isEmpty()) {
                gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.ExileCastSpellTarget(
                        card, ect.controllerId(), ect.spellEffects(), ect.spellType(), ect.copy(), chosen,
                        ect.physicalCard(), ect.putIntoHandIfNotCast()));
                playerInputService.beginPermanentChoice(gameData, ect.controllerId(), nextCandidates,
                        "Choose a target for " + card.getName() + ".");
                gameLogService.append(gameData, GameLog.builder().card(card).text(" targets ")
                        .text(getTargetDisplayName(gameData, permanentId)).text(" — choosing next target.").build());
                return;
            }
        }

        completeExileCast(gameData, ect, chosen, List.of(), ect, permanentId);
    }

    /**
     * A multi-target spell cast from exile whose targets are gone before they are all chosen can't be legally cast:
     * a copy ceases to exist (CR 707.10a), and a real card is back where it was cast from
     * ({@link #returnUncastExileCard}).
     */
    private void abandonExileCastTargets(GameData gameData, PermanentChoiceContext.ExileCastSpellTarget ect) {
        Card card = ect.cardToCast();
        FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, card.getId());
        gameData.spellsGrantedHasteOnEntry.remove(card.getId());
        gameData.spellsGrantedSuspendHasteOnEntry.remove(card.getId());
        String destination = returnUncastExileCard(gameData, ect);
        gameLogService.append(gameData, GameLog.cardThen(card, "'s targets are no longer valid." + destination));
        log.info("Game {} - {} multi-target cast-from-exile has no legal target for a remaining slot",
                gameData.id, card.getName());
        resumeAfterExileCast(gameData, ect.controllerId());
    }

    /**
     * Casts a multi-target spell from exile once every target is chosen ({@code chosen}, in its target groups' order,
     * each group's size in {@code groupSizes}, empty when every group took its most). Its cost increases are paid now,
     * asked when the pool can't pay them ({@code targetChoice} and {@code lastTargetId} complete the choice again).
     */
    private void completeExileCast(GameData gameData, PermanentChoiceContext.ExileCastSpellTarget ect,
                                   List<UUID> chosen, List<Integer> groupSizes,
                                   PermanentChoiceContext targetChoice, UUID lastTargetId) {
        Card card = ect.cardToCast();
        gameData.freeCastTargetsChosenBeforePayment.remove(card.getId());
        if (freeCastCostIncreaseSupport.askAfterTargets(gameData, ect.controllerId(), card, card.getId(),
                targetChoice, lastTargetId, chosen)) {
            return;
        }

        StackEntry entry = new StackEntry(
                ect.spellType(),
                card,
                ect.controllerId(),
                card.getName(),
                new ArrayList<>(ect.spellEffects()),
                0,
                chosen
        );
        if (!groupSizes.isEmpty()) {
            entry.setTargetGroupSizes(groupSizes);
        }
        entry.setCopy(ect.copy());
        entry.setCastCopy(ect.copy());
        entry.setPhysicalCard(ect.physicalCard());
        entry.setCastWithAdventure(ect.physicalCard() != null
                && ect.physicalCard().getCastingOption(com.github.laxika.magicalvibes.model.AdventureCast.class).isPresent()
                && ect.physicalCard().getBackFaceCard() != null
                && ect.physicalCard().getBackFaceCard().getName().equals(card.getName()));
        entry.setCastTransformed(ExileFreeCastSupport.castsTransformedBackFace(ect.physicalCard(), card));
        entry.setSourceZone(Zone.EXILE);
        var exiledEntry = gameData.findExiledCard(entry.getPhysicalCard().getId());
        if (!ect.copy()) {
            entry.setOwnerIdOverride(exiledEntry == null
                    ? entry.getPhysicalCard().getOwnerId() : exiledEntry.ownerId());
        }
        entry.setExileInsteadOfGraveyard(gameData.endExileInsteadOfGraveyard(card.getId()));
        if (gameData.spellsGrantedHasteOnEntry.remove(card.getId())) {
            entry.getGrantedKeywordsOnEntry().add(Keyword.HASTE);
        }
        entry.setSuspendHasteOnEntry(gameData.spellsGrantedSuspendHasteOnEntry.remove(card.getId()));
        if (exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(gameData, entry)) return;
        gameData.removeFromExile(entry.getPhysicalCard().getId());
        CastOfferRounds.cast(gameData, entry);
        gameData.stack.add(entry);

        GameText.Builder targets = GameText.builder();
        for (int i = 0; i < chosen.size(); i++) {
            targets.text(i == 0 ? "" : ", ").append(getTargetDisplayName(gameData, chosen.get(i)));
        }
        GameText targetNames = targets.build();
        spellCastFinalizer.becomesCast(gameData, SpellCastFinalizer.BecomesCast.of(entry, Zone.EXILE)
                .exiledFrom(exiledEntry)
                .logged(GameLog.builder().card(card).text(" targets ").text(targetNames).text(".").build()));
        markCopyRiderCast(gameData, entry);

        resumeAfterExileCast(gameData, ect.controllerId());
    }

    /**
     * A queued copy cast with its targets chosen: what follows its cast ("if you do, you lose N life") is done once
     * the queue finishes ({@link GameData#freeCastCopyRiders}, CR 608.2c).
     */
    private static void markCopyRiderCast(GameData gameData, StackEntry entry) {
        gameData.freeCastCopyRiders.computeIfPresent(entry.getCard().getId(), (id, rider) -> rider.casted());
        gameData.freeCastCopyRiders.computeIfPresent(entry.getPhysicalCard().getId(), (id, rider) -> rider.casted());
    }

    /**
     * Resumes turn flow after a spell cast from exile has been placed on the stack (or fizzled).
     * Improvisation Capstone casts a batch of exiled spells; a targeted one pauses for target
     * selection, so resume casting the remainder of the queue before yielding priority.
     */
    private void resumeAfterExileCast(GameData gameData, UUID controllerId) {
        exileFreeCastQueueSupport.castNextFromQueue(gameData, controllerId);
    }

    public void handleOpponentChosenSpellTarget(GameData gameData, UUID chosenId,
                                                 PermanentChoiceContext.OpponentChosenSpellTarget context) {
        if (context.chosenOpponentId() == null) {
            List<UUID> validTargets = targetLegalityService.computeValidOpponentChosenTargetPermanents(
                    gameData, context.cardToCast(), context.caster().getId(), chosenId,
                    context.cast().request().xValue(), false);
            if (validTargets.isEmpty()) {
                throw new IllegalStateException("No legal creature target remains");
            }
            gameData.interaction.setPermanentChoiceContext(
                    new PermanentChoiceContext.OpponentChosenSpellTarget(context.cardToCast(), context.cast(), chosenId));
            playerInputService.beginPermanentChoice(gameData, chosenId, validTargets,
                    "Choose a creature for " + context.cardToCast().getName() + ".");
            return;
        }

        if (!context.chosenOpponentId().equals(gameQueryService.findPermanentController(gameData, chosenId))
                || !targetLegalityService.checkSpellTargeting(
                gameData, context.cardToCast(), chosenId, null, context.caster().getId(),
                EffectResolution.needsTarget(context.cardToCast()),
                context.cast().request().xValue(),
                false, false).isEmpty()) {
            throw new IllegalStateException("Invalid creature target");
        }

        spellCastingService.playCardAfterOpponentChosenTarget(
                gameData, context.cast(), chosenId, context.chosenOpponentId());
        if (!gameData.interaction.isAwaitingInput()) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        }
    }

    public void handleOpponentChosenSpellTargets(GameData gameData, UUID chosenId,
                                                  PermanentChoiceContext.OpponentChosenSpellTargets context) {
        Card card = context.cardToCast();
        int targetPosition = card.getOpponentChosenSpellTargetIndices().get(context.nextTargetIndex());
        int groupIndex = targetGroupIndexForPosition(card, targetPosition);
        int xValue = context.cast().request().xValue();

        if (context.chosenOpponentId() == null) {
            List<UUID> validTargets = targetLegalityService.computeValidOpponentChosenTargetGroupPermanents(
                    gameData, card, context.caster().getId(), chosenId, groupIndex, xValue, false);
            if (validTargets.isEmpty()) {
                throw new IllegalStateException("No legal target remains");
            }
            gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.OpponentChosenSpellTargets(
                    card, context.cast(), context.selectedTargets(), context.nextTargetIndex(), chosenId));
            playerInputService.beginPermanentChoice(gameData, chosenId, validTargets,
                    "Choose a target for " + card.getName() + ".");
            return;
        }

        List<UUID> validTargets = targetLegalityService.computeValidOpponentChosenTargetGroupPermanents(
                gameData, card, context.caster().getId(), context.chosenOpponentId(), groupIndex, xValue, false);
        if (!validTargets.contains(chosenId)) {
            throw new IllegalStateException("Invalid target");
        }

        Map<Integer, UUID> selectedTargets = new HashMap<>(context.selectedTargets());
        selectedTargets.put(targetPosition, chosenId);
        int nextTargetIndex = context.nextTargetIndex() + 1;
        if (nextTargetIndex < card.getOpponentChosenSpellTargetIndices().size()) {
            int nextTargetPosition = card.getOpponentChosenSpellTargetIndices().get(nextTargetIndex);
            int nextGroupIndex = targetGroupIndexForPosition(card, nextTargetPosition);
            List<UUID> validOpponentIds = targetLegalityService.computeValidOpponentChosenTargetGroupPlayers(
                    gameData, card, context.caster().getId(), nextGroupIndex, xValue, false);
            if (validOpponentIds.isEmpty()) {
                throw new IllegalStateException("No legal opponent can choose a target");
            }
            gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.OpponentChosenSpellTargets(
                    card, context.cast(), selectedTargets, nextTargetIndex, null));
            playerInputService.beginPermanentChoice(gameData, context.caster().getId(), validOpponentIds,
                    "Choose an opponent to choose a target for " + card.getName() + ".");
            return;
        }

        List<UUID> targetIds = new ArrayList<>();
        for (int positionIndex = 0; positionIndex < card.getMultiTargetFilters().size(); positionIndex++) {
            UUID targetId = selectedTargets.get(positionIndex);
            if (targetId == null) {
                throw new IllegalStateException("Missing spell target");
            }
            targetIds.add(targetId);
        }
        spellCastingService.playCardAfterOpponentChosenTargets(gameData, context.cast(), targetIds);
        if (!gameData.interaction.isAwaitingInput()) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        }
    }

    private int targetGroupIndexForPosition(Card card, int positionIndex) {
        int positionOffset = 0;
        for (TargetGroup target : card.getTargetGroups()) {
            int targetCount = target.getMaxTargets();
            if (positionIndex < positionOffset + targetCount) {
                return target.getIndex();
            }
            positionOffset += targetCount;
        }
        throw new IllegalArgumentException("Unknown spell target position");
    }

    private boolean isValidSpellTarget(GameData gameData, Card card, List<CardEffect> spellEffects,
                                       UUID targetId, UUID controllerId, int xValue) {
        return EffectResolution.needsSpellTarget(spellEffects)
                && targetLegalityService.checkSpellTargetOnStack(
                        gameData, targetId, card.getTargetFilter(), controllerId, null, xValue).isEmpty();
    }

    /** The target {@code targetId} as the log names it: a face-down one only to the players who may look at it. */
    private GameText getTargetDisplayName(GameData gameData, UUID targetId) {
        String playerName = gameData.playerIdToName.get(targetId);
        if (playerName != null) return GameText.plain(playerName);

        for (StackEntry se : gameData.stack) {
            if (se.isIdentifiedBy(targetId)) return GameText.of(FaceDownVisibility.descriptionRef(gameData, se));
        }

        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
            if (battlefield == null) continue;
            for (Permanent p : battlefield) {
                if (p.getId().equals(targetId)) return GameText.of(FaceDownVisibility.ref(gameData, p));
            }
        }

        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, targetId);
        if (graveyardCard != null) return GameText.plain(graveyardCard.getName());

        return GameText.plain(targetId.toString());
    }
}
