package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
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
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileResolutionCastSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.DealDividedDamageSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.CopySupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PsychicBattleSupport;
import com.github.laxika.magicalvibes.service.trigger.pipeline.SpellEvents;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostAnnouncementSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastTargetSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.AlternativeCostPaymentSupport;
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
    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.AmountEvaluationService amountEvaluationService;

    private final GameQueryService gameQueryService;
    private final GraveyardService graveyardService;
    private final GameLogService gameLogService;
    private final SpellEvents spellEvents;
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
    private final ExileResolutionCastSupport exileResolutionCastSupport;
    private final TargetLegalityService targetLegalityService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final CopySupport copySupport;
    private final LifeSupport lifeSupport;
    private final DealDividedDamageSupport dealDividedDamageSupport;
    @Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostIncreaseSupport
            freeCastCostIncreaseSupport;
    @Autowired
    @Lazy
    private FreeCastTargetSupport freeCastTargetSupport;
    @Autowired
    @Lazy
    private AlternativeCostPaymentSupport alternativeCostPaymentSupport;

    public PermanentChoiceSpellHandlerService(GameQueryService gameQueryService,
                                              GraveyardService graveyardService,
                                              GameLogService gameLogService,
                                              SpellEvents spellEvents,
                                              TargetTriggers targetTriggers,
                                              PlayerInputService playerInputService,
                                              @Lazy ExileFreeCastQueueSupport exileFreeCastQueueSupport,
                                              ExileCastTargetSupport exileCastTargetSupport,
                                              @Lazy InputCompletionService inputCompletionService,
                                              PsychicBattleSupport psychicBattleSupport,
                                              @Lazy SpellCastingService spellCastingService,
                                              @Lazy ExileResolutionCastSupport exileResolutionCastSupport,
                                              TargetLegalityService targetLegalityService,
                                              InteractionHandlerRegistry interactionHandlerRegistry,
                                              CopySupport copySupport,
                                              LifeSupport lifeSupport,
                                              DealDividedDamageSupport dealDividedDamageSupport) {
        this.gameQueryService = gameQueryService;
        this.graveyardService = graveyardService;
        this.gameLogService = gameLogService;
        this.spellEvents = spellEvents;
        this.targetTriggers = targetTriggers;
        this.playerInputService = playerInputService;
        this.exileFreeCastQueueSupport = exileFreeCastQueueSupport;
        this.exileCastTargetSupport = exileCastTargetSupport;
        this.inputCompletionService = inputCompletionService;
        this.psychicBattleSupport = psychicBattleSupport;
        this.spellCastingService = spellCastingService;
        this.exileResolutionCastSupport = exileResolutionCastSupport;
        this.targetLegalityService = targetLegalityService;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.copySupport = copySupport;
        this.lifeSupport = lifeSupport;
        this.dealDividedDamageSupport = dealDividedDamageSupport;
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

    public void handleLibraryCastSpellTarget(GameData gameData, UUID permanentId, PermanentChoiceContext.LibraryCastSpellTarget lct) {
        completeLibraryCast(gameData, permanentId, null, lct);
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
            case PermanentChoiceContext.PaidExileCastSpellTarget pct ->
                    exileResolutionCastSupport.completeTargets(gameData, targets.chosenTargets(), pct);
            case PermanentChoiceContext.LibraryCastSpellTarget lct -> completeLibraryCast(gameData, null, targets, lct);
            case PermanentChoiceContext.GraveyardCastSpellTarget gct ->
                    completeGraveyardCast(gameData, null, targets, gct);
            case PermanentChoiceContext.HandCastSpellTarget hct -> completeHandCast(gameData, null, targets, hct);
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

    /** The stack entry of a free cast that takes {@code targets}, each group's size recorded with them. */
    private static StackEntry multiTargetEntry(StackEntryType spellType, Card card, UUID controllerId, String name,
                                               List<CardEffect> spellEffects, int xValue,
                                               PermanentChoiceContext.FreeCastTargets targets) {
        StackEntry entry = new StackEntry(spellType, card, controllerId, name, new ArrayList<>(spellEffects), xValue,
                targets.chosenTargets());
        entry.setTargetGroupSizes(targets.groupSizes());
        return entry;
    }

    /** The targets of a free cast as the log names them. */
    private GameText targetNames(GameData gameData, List<UUID> targetIds) {
        GameText.Builder names = GameText.builder();
        for (int i = 0; i < targetIds.size(); i++) {
            names.text(i == 0 ? "" : ", ").append(getTargetDisplayName(gameData, targetIds.get(i)));
        }
        return names.build();
    }

    /**
     * Completes a library or outside-the-game cast's target choice: with {@code permanentId}, its one target; with
     * {@code targets}, every target of a spell that takes more.
     */
    private void completeLibraryCast(GameData gameData, UUID permanentId,
                                     PermanentChoiceContext.FreeCastTargets targets,
                                     PermanentChoiceContext.LibraryCastSpellTarget lct) {
        boolean multiTarget = targets != null;
        Permanent target = multiTarget ? null : gameQueryService.findPermanentById(gameData, permanentId);
        boolean isPlayerTarget = !multiTarget && gameData.playerIds.contains(permanentId);
        boolean isSpellTarget = !multiTarget && isValidSpellTarget(gameData, lct.cardToCast(), lct.spellEffects(),
                permanentId, lct.controllerId(), 0);
        boolean chosenBeforePayment = gameData.freeCastTargetsChosenBeforePayment.remove(lct.cardToCast().getId());

        if (chosenBeforePayment || target != null || isPlayerTarget || isSpellTarget
                || multiTarget && freeCastTargetsLegal(gameData, lct.cardToCast(), targets)) {
            if (freeCastCostIncreaseSupport.askAfterTargets(gameData, lct.controllerId(), lct.cardToCast(),
                    lct.cardToCast().getId(), multiTarget ? targets : lct, permanentId)) {
                return;
            }
            StackEntry entry = multiTarget
                    ? multiTargetEntry(lct.spellType(), lct.cardToCast(), lct.controllerId(),
                            lct.cardToCast().getName(), lct.spellEffects(), 0, targets)
                    : new StackEntry(
                    lct.spellType(),
                    lct.cardToCast(),
                    lct.controllerId(),
                    lct.cardToCast().getName(),
                    new ArrayList<>(lct.spellEffects()),
                    0,
                    permanentId,
                    null,
                    null,
                    isSpellTarget ? Zone.STACK : null,
                    null,
                    null
            );
            entry.setSourceZone(lct.sourceZone());
            if (lct.physicalCard() != null) {
                entry.setPhysicalCard(lct.physicalCard());
                entry.setCastWithAdventure(true);
            }
            if (lct.ownerIdOverride() != null) {
                entry.setOwnerIdOverride(lct.ownerIdOverride());
                entry.setSourceZone(Zone.OUTSIDE_GAME);
            }
            if (exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(gameData, entry, lct.controllerId(),
                    lct.cardsToBottom())) {
                return;
            }
            gameData.stack.add(entry);

            gameData.recordSpellCast(lct.controllerId(), lct.cardToCast());
            gameData.priorityPassedBy.clear();

            GameText targetName = multiTarget ? targetNames(gameData, targets.chosenTargets())
                    : isPlayerTarget
                    ? GameText.plain(gameData.playerIdToName.get(permanentId))
                    : isSpellTarget || target == null ? getTargetDisplayName(gameData, permanentId)
                    : GameText.of(FaceDownVisibility.ref(gameData, target));
            
            gameLogService.append(gameData, GameLog.builder().card(lct.cardToCast()).text(" targets ").text(targetName)
                    .text(".").build());
            log.info("Game {} - {} cast-from-library targets {}", gameData.id, lct.cardToCast().getName(), targetName);

            spellEvents.cast(gameData, lct.cardToCast(), lct.controllerId(),
                    lct.ownerIdOverride() != null ? Zone.OUTSIDE_GAME : lct.sourceZone());
            targetTriggers.checkBecomesTargetOfSpellTriggers(gameData);
            if (lct.cardsToBottom() != null) {
                beginBottomReorder(gameData, lct.controllerId(), lct.cardsToBottom());
                if (gameData.interaction.isAwaitingInput()) {
                    return;
                }
            }
        } else if (lct.cardsToBottom() != null) {
            List<Card> uncastCards = new ArrayList<>(lct.cardsToBottom());
            uncastCards.add(lct.cardToCast());
            beginBottomReorder(gameData, lct.controllerId(), uncastCards);
            log.info("Game {} - {} Ripple cast target no longer exists", gameData.id, lct.cardToCast().getName());
        } else {
            UUID ownerId = lct.ownerIdOverride() != null ? lct.ownerIdOverride() : lct.controllerId();
            if (lct.ownerIdOverride() != null) {
                gameData.playerSideboards.computeIfAbsent(ownerId, ignored -> new ArrayList<>())
                        .add(lct.cardToCast());
            } else {
                graveyardService.addCardToGraveyard(gameData, ownerId,
                        lct.physicalCard() != null ? lct.physicalCard() : lct.cardToCast());
            }
            String destination = lct.ownerIdOverride() != null
                    ? "'s target is no longer valid. It remains outside the game."
                    : "'s target is no longer valid. It is put into the graveyard.";
            gameLogService.append(gameData, GameLog.cardThen(lct.cardToCast(), destination));
            log.info("Game {} - {} cast-from-library target no longer exists", gameData.id, lct.cardToCast().getName());
        }

        checkDiscoverTriggers(gameData, lct);

        if (!gameData.interaction.isAwaitingInput()) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        }
    }

    private void checkDiscoverTriggers(GameData gameData, PermanentChoiceContext.LibraryCastSpellTarget context) {
        if (context.discoverValue() != null) {
            ActionEvents.discovered(gameData, context.controllerId(),
                    context.discoverValue());
        }
    }

    private void beginBottomReorder(GameData gameData, UUID ownerId, List<Card> cards) {
        if (cards.isEmpty()) {
            return;
        }
        if (cards.size() == 1) {
            gameData.playerDecks.get(ownerId).add(cards.getFirst());
            return;
        }
        interactionHandlerRegistry.begin(gameData, new com.github.laxika.magicalvibes.model.PendingInteraction.LibraryReorder(
                ownerId,
                new ArrayList<>(cards),
                true,
                ownerId,
                "Put these cards on the bottom of your library in any order (first chosen will be closest to the top)."));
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
                    ect.cardToCast().getId(), ect, permanentId)) {
                return;
            }
            if (ect.resolutionCast() || ect.putOnBottomOfOwnersLibraryInsteadOfGraveyard()) {
                try {
                    Player caster = new Player(ect.controllerId(), gameData.playerIdToName.get(ect.controllerId()));
                    if (castsOtherFace(ect)) {
                        spellCastingService.playCardFromExileAsResolutionCast(gameData, caster,
                                ect.cardToCast().getId(), ect.xValue(), permanentId, List.of(),
                                ect.putOnBottomOfOwnersLibraryInsteadOfGraveyard(), castsAdventure(ect),
                                castsModalBackFace(ect));
                    } else {
                        spellCastingService.playCardFromExileAsResolutionCast(gameData, caster,
                                ect.cardToCast().getId(), ect.xValue(), permanentId, ect.copy(),
                                ect.putOnBottomOfOwnersLibraryInsteadOfGraveyard());
                    }
                    exileCastTargetSupport.resolveAfterSuccessfulCast(gameData, ect.cardToCast(), ect.controllerId(),
                            ect.sourcePermanentId(), ect.afterSuccessfulCastEffect());
                    // "If you do, you lose N life" follows the cast as a step of its own (CR 608.2c, CR 616.1).
                    lifeSupport.loseLifeAsStepOfParkedResolution(gameData,
                            Map.of(ect.controllerId(), ect.lifeLossAfterCast()), ect.cardToCast().getName());
                } catch (IllegalStateException ex) {
                    if (gameData.mayPlayFromOutsideGame(ect.cardToCast().getId())) {
                        gameData.spendPlayFromOutsideGame(ect.cardToCast().getId());
                        log.info("Game {} - outside-game cast of {} could not be completed",
                                gameData.id, ect.cardToCast().getName());
                    } else if (ect.copy()) {
                        gameData.removeFromExile(ect.cardToCast().getId());
                        gameLogService.append(gameData, GameLog.cardThen(ect.cardToCast(),
                                " can't be cast and ceases to exist."));
                    } else {
                        gameData.setExilePlayCostModifier(ect.cardToCast().getId(), null);
                        log.info("Game {} - normal-cost exile cast of {} could not be completed",
                                gameData.id, ect.cardToCast().getName());
                    }
                }
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
            if (ect.genericCostReduction() > 0 || ect.payManaCost()) {
                try {
                    Player player = new Player(ect.controllerId(), gameData.playerIdToName.get(ect.controllerId()));
                    if (castsOtherFace(ect)) {
                        spellCastingService.playCardFromExileAsResolutionCast(gameData, player,
                                ect.cardToCast().getId(), ect.xValue(), permanentId, List.of(), false,
                                castsAdventure(ect), castsModalBackFace(ect));
                    } else if (ect.payManaCost()) {
                        spellCastingService.playCardFromExileAsResolutionCast(gameData, player,
                            ect.cardToCast().getId(), ect.xValue(), permanentId, ect.copy());
                    } else {
                        spellCastingService.playCardFromExileAsResolutionCast(gameData, player,
                            ect.cardToCast().getId(), ect.xValue(), permanentId);
                    }
                } catch (IllegalStateException ex) {
                    if (staysExiledWhenNotCast(ect)) {
                        gameData.setExilePlayCostModifier(ect.cardToCast().getId(), null);
                    }
                    if (ect.payManaCost() && ect.copy()) {
                        gameData.removeFromExile(ect.cardToCast().getId());
                    }
                    log.info("Game {} - exile cast of {} could not be completed",
                            gameData.id, ect.cardToCast().getName());
                }
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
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
            if (gameData.removeFromExile(entry.getPhysicalCard().getId()) && !ect.copy()) {
                gameData.recordCardPlayedFromExile(ect.controllerId());
            }
            CastOfferRounds.cast(gameData, entry);
            gameData.stack.add(entry);

            gameData.recordSpellCast(ect.controllerId(), ect.cardToCast());
            gameData.priorityPassedBy.clear();

            GameText targetName = getTargetDisplayName(gameData, permanentId);
            gameLogService.append(gameData, GameLog.builder().card(ect.cardToCast()).text(" targets ").text(targetName)
                    .text(" (Knowledge Pool).").build());
            log.info("Game {} - {} cast-from-exile targets {}", gameData.id, ect.cardToCast().getName(), targetName);

            spellEvents.cast(
                    gameData, ect.cardToCast(), ect.controllerId(), Zone.EXILE, exiledFrom(exiledEntry, ect));
            targetTriggers.checkBecomesTargetOfSpellTriggers(gameData);
            markCopyRiderCast(gameData, entry);
        } else {
            gameData.spellsGrantedHasteOnEntry.remove(ect.cardToCast().getId());
            gameData.spellsGrantedSuspendHasteOnEntry.remove(ect.cardToCast().getId());
            if (staysExiledWhenNotCast(ect)) {
                gameData.setExilePlayCostModifier(ect.cardToCast().getId(), null);
                gameLogService.append(gameData, GameLog.cardThen(ect.cardToCast(),
                        "'s target is no longer valid and it stays exiled."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
            if (ect.payManaCost() && ect.copy()) {
                gameData.removeFromExile(ect.cardToCast().getId());
                gameData.interaction.clearPermanentChoiceContext();
                gameLogService.append(gameData, GameLog.cardThen(ect.cardToCast(),
                        "'s target is no longer valid and the copy ceases to exist."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
            gameLogService.append(gameData, GameLog.cardThen(ect.cardToCast(),
                    "'s target is no longer valid." + returnUncastExileCard(gameData, ect)));
            log.info("Game {} - {} cast-from-exile target no longer exists", gameData.id, ect.cardToCast().getName());
        }

        resumeAfterExileCast(gameData, ect.controllerId());
    }

    /**
     * Whether the real card of the exile cast {@code ect} stays in exile when the cast can't be completed: a
     * reduced-cost or normal-cost cast from exile, which returns the game to before the cast (CR 601.2).
     */
    private static boolean staysExiledWhenNotCast(PermanentChoiceContext.ExileCastSpellTarget ect) {
        return !ect.copy() && !ect.resolutionCast()
                && (ect.genericCostReduction() > 0 || ect.putOnBottomOfOwnersLibraryInsteadOfGraveyard()
                || ect.payManaCost());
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

    /**
     * Whether the exile cast {@code ect} completes casts its card as another face: an adventurer card as its Adventure
     * or a modal double-faced card as its back face (CR 716.3, 712.8b).
     */
    private static boolean castsOtherFace(PermanentChoiceContext.ExileCastSpellTarget ect) {
        return castsAdventure(ect) || castsModalBackFace(ect);
    }

    /** Whether the exile cast {@code ect} completes casts its modal double-faced card as its back face (CR 712.8b). */
    private static boolean castsModalBackFace(PermanentChoiceContext.ExileCastSpellTarget ect) {
        return ect.physicalCard() != null && ect.physicalCard().isModalDoubleFaced()
                && ect.physicalCard().getBackFaceCard() != null
                && ect.physicalCard().getBackFaceCard().getName().equals(ect.cardToCast().getName());
    }

    /** Whether the exile cast {@code ect} completes casts its adventurer card as its Adventure (CR 716.3). */
    private static boolean castsAdventure(PermanentChoiceContext.ExileCastSpellTarget ect) {
        return ect.physicalCard() != null
                && ect.physicalCard().getCastingOption(com.github.laxika.magicalvibes.model.AdventureCast.class)
                .isPresent()
                && ect.physicalCard().getBackFaceCard() != null
                && ect.physicalCard().getBackFaceCard().getName().equals(ect.cardToCast().getName());
    }

    public void handlePaidExileCastSpellTarget(GameData gameData, UUID permanentId,
                                               PermanentChoiceContext.PaidExileCastSpellTarget context) {
        exileResolutionCastSupport.completeTarget(gameData, permanentId, context);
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
                        ect.genericCostReduction(), ect.resolutionCast(), ect.lifeLossAfterCast(),
                        ect.putOnBottomOfOwnersLibraryInsteadOfGraveyard(), ect.payManaCost(),
                        ect.afterSuccessfulCastEffect(), ect.sourcePermanentId(), ect.xValue(), ect.physicalCard(),
                        ect.putIntoHandIfNotCast()));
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
     * ({@link #returnUncastExileCard}); a card a reduced or normal-cost cast left in exile stays there.
     */
    private void abandonExileCastTargets(GameData gameData, PermanentChoiceContext.ExileCastSpellTarget ect) {
        Card card = ect.cardToCast();
        FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, card.getId());
        gameData.spellsGrantedHasteOnEntry.remove(card.getId());
        gameData.spellsGrantedSuspendHasteOnEntry.remove(card.getId());
        String destination = "";
        if (staysExiledWhenNotCast(ect)) {
            gameData.setExilePlayCostModifier(card.getId(), null);
        } else if (ect.payManaCost() && ect.copy()) {
            gameData.removeFromExile(card.getId());
        } else {
            destination = returnUncastExileCard(gameData, ect);
        }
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
                targetChoice, lastTargetId)) {
            return;
        }
        if (castsOtherFace(ect) && (ect.resolutionCast() || ect.putOnBottomOfOwnersLibraryInsteadOfGraveyard()
                || ect.genericCostReduction() > 0 || ect.payManaCost())) {
            // A paid cast of an Adventure or a back face: its card goes on the stack with that face's targets
            // (CR 716.3b, 712.8c).
            try {
                spellCastingService.playCardFromExileAsResolutionCast(gameData,
                        new Player(ect.controllerId(), gameData.playerIdToName.get(ect.controllerId())),
                        card.getId(), ect.xValue(), null, chosen, ect.putOnBottomOfOwnersLibraryInsteadOfGraveyard(),
                        castsAdventure(ect), castsModalBackFace(ect));
                if (ect.resolutionCast()) {
                    exileCastTargetSupport.resolveAfterSuccessfulCast(gameData, card, ect.controllerId(),
                            ect.sourcePermanentId(), ect.afterSuccessfulCastEffect());
                    lifeSupport.loseLifeAsStepOfParkedResolution(gameData,
                            Map.of(ect.controllerId(), ect.lifeLossAfterCast()), card.getName());
                }
            } catch (IllegalStateException ex) {
                gameData.setExilePlayCostModifier(card.getId(), null);
                if (gameData.mayPlayFromOutsideGame(card.getId())) {
                    gameData.spendPlayFromOutsideGame(card.getId());
                }
                log.info("Game {} - multi-target exile cast of the face {} could not be completed",
                        gameData.id, card.getName());
            }
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (ect.resolutionCast()) {
            try {
                spellCastingService.playCardFromExileAsResolutionCast(gameData,
                        new Player(ect.controllerId(), gameData.playerIdToName.get(ect.controllerId())),
                        card.getId(), ect.xValue(), chosen, ect.copy());
                exileCastTargetSupport.resolveAfterSuccessfulCast(gameData, card, ect.controllerId(),
                        ect.sourcePermanentId(), ect.afterSuccessfulCastEffect());
                // "If you do, you lose N life" follows the cast as a step of its own (CR 608.2c, CR 616.1).
                lifeSupport.loseLifeAsStepOfParkedResolution(gameData,
                        Map.of(ect.controllerId(), ect.lifeLossAfterCast()), card.getName());
            } catch (IllegalStateException ex) {
                gameData.removeFromExile(card.getId());
            }
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (ect.putOnBottomOfOwnersLibraryInsteadOfGraveyard()) {
            try {
                spellCastingService.playCardFromExileAsResolutionCast(gameData,
                        new Player(ect.controllerId(), gameData.playerIdToName.get(ect.controllerId())),
                            card.getId(), ect.xValue(), chosen, false, true);
            } catch (IllegalStateException ex) {
                gameData.setExilePlayCostModifier(card.getId(), null);
                log.info("Game {} - normal-cost multi-target exile cast of {} could not be completed",
                        gameData.id, card.getName());
            }
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (ect.genericCostReduction() > 0 || ect.payManaCost()) {
            try {
                Player player = new Player(ect.controllerId(), gameData.playerIdToName.get(ect.controllerId()));
                if (ect.payManaCost()) {
                    spellCastingService.playCardFromExileAsResolutionCast(gameData, player,
                            card.getId(), ect.xValue(), chosen, ect.copy());
                } else {
                    spellCastingService.playCardFromExileAsResolutionCast(gameData, player,
                            card.getId(), ect.xValue(), chosen);
                }
            } catch (IllegalStateException ex) {
                if (staysExiledWhenNotCast(ect)) {
                    gameData.setExilePlayCostModifier(card.getId(), null);
                }
                if (ect.payManaCost() && ect.copy()) {
                    gameData.removeFromExile(card.getId());
                }
                log.info("Game {} - reduced-cost multi-target exile cast of {} could not be completed",
                        gameData.id, card.getName());
            }
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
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
        if (gameData.removeFromExile(entry.getPhysicalCard().getId()) && !ect.copy()) {
            gameData.recordCardPlayedFromExile(ect.controllerId());
        }
        CastOfferRounds.cast(gameData, entry);
        gameData.stack.add(entry);

        gameData.recordSpellCast(ect.controllerId(), card);
        gameData.priorityPassedBy.clear();

        GameText.Builder targets = GameText.builder();
        for (int i = 0; i < chosen.size(); i++) {
            targets.text(i == 0 ? "" : ", ").append(getTargetDisplayName(gameData, chosen.get(i)));
        }
        GameText targetNames = targets.build();

        gameLogService.append(gameData, GameLog.builder().card(card).text(" targets ").text(targetNames).text(".")
                .build());
        log.info("Game {} - {} multi-target cast-from-exile targets {}", gameData.id, card.getName(), targetNames);

        spellEvents.cast(
                gameData, card, ect.controllerId(), Zone.EXILE, exiledFrom(exiledEntry, ect));
        targetTriggers.checkBecomesTargetOfSpellTriggers(gameData);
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

    public void handleGraveyardCastSpellTarget(GameData gameData, UUID permanentId, PermanentChoiceContext.GraveyardCastSpellTarget gct) {
        completeGraveyardCast(gameData, permanentId, null, gct);
    }

    /**
     * The spell a graveyard cast puts on the stack, with {@code permanentId} as its one target or {@code targets}, when
     * not null, as its every target.
     */
    private StackEntry graveyardCastEntry(PermanentChoiceContext.GraveyardCastSpellTarget gct, Card spellCard,
                                          UUID permanentId, PermanentChoiceContext.FreeCastTargets targets,
                                          boolean isGraveyardTarget, boolean isSpellTarget) {
        StackEntry entry = targets != null
                ? multiTargetEntry(gct.spellType(), gct.cardToCast(), gct.controllerId(), spellCard.getName(),
                        gct.spellEffects(), gct.xValue(), targets)
                : new StackEntry(
                gct.spellType(),
                gct.cardToCast(),
                gct.controllerId(),
                spellCard.getName(),
                new ArrayList<>(gct.spellEffects()),
                gct.xValue(),
                permanentId,
                null
        );
        if (isGraveyardTarget) entry.setTargetZone(Zone.GRAVEYARD);
        if (isSpellTarget) entry.setTargetZone(Zone.STACK);
        entry.setCastWithAdventure(gct.castWithAdventure());
        if (gct.modalDoubleFacedCard() != null) {
            entry.setPhysicalCard(gct.modalDoubleFacedCard());
        }
        entry.setExileInsteadOfGraveyard(gct.exileInsteadOfGraveyard());
        entry.setOwnerIdOverride(gct.ownerId());
        entry.setSourceZone(Zone.GRAVEYARD);
        return entry;
    }

    /**
     * Completes a graveyard cast's target choice: with {@code permanentId}, its one target; with {@code targets},
     * every target of a spell that takes more.
     */
    private void completeGraveyardCast(GameData gameData, UUID permanentId,
                                       PermanentChoiceContext.FreeCastTargets targets,
                                       PermanentChoiceContext.GraveyardCastSpellTarget gct) {
        boolean multiTarget = targets != null;
        Permanent target = multiTarget ? null : gameQueryService.findPermanentById(gameData, permanentId);
        boolean isPlayerTarget = !multiTarget && gameData.playerIds.contains(permanentId);
        Card spellCard = gct.castWithAdventure() ? gct.cardToCast().getBackFaceCard() : gct.cardToCast();

        Card graveyardTarget = multiTarget ? null : gameQueryService.findCardInGraveyardById(gameData, permanentId);
        boolean isGraveyardTarget = graveyardTarget != null && gct.spellEffects().stream()
                .anyMatch(effect -> effect.targetSpec().admits(
                        com.github.laxika.magicalvibes.model.effect.TargetPredicate.Kind.GRAVEYARD_CARD));
        if (isGraveyardTarget) {
            try {
                targetLegalityService.validateGraveyardEffectTargetOnly(
                        gameData, spellCard, gct.spellEffects(), permanentId, gct.xValue(), gct.controllerId());
            } catch (IllegalStateException ex) {
                isGraveyardTarget = false;
            }
        }
        boolean isSpellTarget = !multiTarget && !isGraveyardTarget && isValidSpellTarget(
                gameData, spellCard, gct.spellEffects(), permanentId, gct.controllerId(), gct.xValue());
        boolean chosenBeforePayment = gameData.freeCastTargetsChosenBeforePayment.remove(gct.cardToCast().getId());
        if (chosenBeforePayment || target != null || isPlayerTarget || isGraveyardTarget || isSpellTarget
                || multiTarget && freeCastTargetsLegal(gameData, spellCard, targets)) {
            String tieredManaCost = gct.tieredManaCost() == null ? "" : gct.tieredManaCost();
            UUID castCardId = gct.cardToCast().getId();
            if (!chosenBeforePayment && gct.withoutPayingManaCost() && tieredManaCost.isEmpty()
                    && !gameData.alternativeCostPaymentsAfterTargets.containsKey(castCardId)
                    && freeCastCostIncreaseSupport.paysAfterTargets(gameData, castCardId)
                    && spellCastingService.beginResolutionCastGraveyardTargetChoice(gameData, graveyardCastEntry(
                            gct, spellCard, permanentId, targets, isGraveyardTarget, isSpellTarget))) {
                // Its graveyard card targets are chosen before its cost increases are paid (CR 601.2c, 601.2h).
                return;
            }
            if (freeCastCostIncreaseSupport.askAfterTargets(gameData, gct.controllerId(), spellCard,
                    castCardId, multiTarget ? targets : gct, permanentId)) {
                return;
            }
            AlternativeCostPaymentSupport.Paid paid = alternativeCostPaymentSupport.pay(gameData, gct.controllerId(),
                    gct.cardToCast(), new GameData.AlternativeCostAfterTargetsReplay(
                            multiTarget ? targets : gct, permanentId, null, null));
            if (paid.status() == AlternativeCostPaymentSupport.Status.ASKED) {
                return;
            }
            if (paid.status() == AlternativeCostPaymentSupport.Status.UNPAYABLE) {
                UUID ownerId = gct.ownerId() != null ? gct.ownerId() : gct.controllerId();
                graveyardService.addCardToGraveyard(gameData, ownerId, gct.physicalCard());
                gameLogService.append(gameData, GameLog.cardThen(gct.cardToCast(),
                        " can't be cast because its cost can't be paid."));
                copySupport.flushDeferredGraveyardCastCopies(gameData);
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
            if (!gct.withoutPayingManaCost() || !tieredManaCost.isEmpty()) {
                try {
                    // CR 702.183a: a chosen tier's cost is an additional cost, paid even for a free cast.
                    spellCastingService.paySpellManaCostFromNonHandZone(gameData, gct.controllerId(), spellCard, gct.xValue(),
                            Zone.GRAVEYARD, gct.anyManaType(),
                            gct.withoutPayingManaCost() ? "{" + gct.baseGenericCost() + "}" : null, tieredManaCost);
                } catch (IllegalStateException ex) {
                    FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, gct.cardToCast().getId());
                    UUID ownerId = gct.ownerId() != null ? gct.ownerId() : gct.controllerId();
                    graveyardService.addCardToGraveyard(gameData, ownerId, gct.physicalCard());
                    gameLogService.append(gameData, GameLog.cardThen(gct.cardToCast(), " can't be cast because its mana cost can't be paid."));
                    copySupport.flushDeferredGraveyardCastCopies(gameData);
                    inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                    return;
                }
            }
            if (gct.castWithAdventure()) {
                int manaSpent = gameData.getSpellCastManaSpent(spellCard.getId());
                gameData.clearSpellCastManaSpent(spellCard.getId());
                gameData.addSpellCastManaSpent(gct.cardToCast().getId(), manaSpent);
            }
            StackEntry entry = graveyardCastEntry(gct, spellCard, permanentId, targets, isGraveyardTarget,
                    isSpellTarget);
            try {
                if (exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(gameData, entry)) return;
            } catch (IllegalStateException ex) {
                UUID ownerId = gct.ownerId() != null ? gct.ownerId() : gct.controllerId();
                graveyardService.addCardToGraveyard(gameData, ownerId, gct.physicalCard());
                gameLogService.append(gameData, GameLog.cardThen(gct.cardToCast(),
                        " can't be cast because its additional cost can't be paid."));
                copySupport.flushDeferredGraveyardCastCopies(gameData);
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
            CastOfferRounds.cast(gameData, gct.physicalCard().getId());
            gameData.stack.add(entry);

            copySupport.copyGraveyardCastSpell(gameData, entry, gct.cardToCast(), gct.controllerId(),
                    gct.copyCount());

            exileCastTargetSupport.resolveAfterSuccessfulCast(gameData, gct.cardToCast(), gct.controllerId(),
                    gct.sourcePermanentId(), gct.afterSuccessfulCastEffect());

            Card castCharacteristics = gct.castWithAdventure()
                    ? gct.cardToCast().createRuntimeCopyWithFace(spellCard) : gct.cardToCast();
            if (gct.castWithAdventure()) {
                castCharacteristics.freeze();
            }
            gameData.recordSpellCast(gct.controllerId(), castCharacteristics);
            if (gct.restrictAdditionalSpellsThisTurn()) {
                gameData.preventAdditionalSpellCastsThisTurn(gct.cardToCast().getName(), gct.controllerId());
            }
            gameData.priorityPassedBy.clear();

            GameText targetName = multiTarget ? targetNames(gameData, targets.chosenTargets())
                    : isPlayerTarget
                    ? GameText.plain(gameData.playerIdToName.get(permanentId))
                    : isGraveyardTarget ? GameText.plain(graveyardTarget.getName())
                    : isSpellTarget || target == null ? getTargetDisplayName(gameData, permanentId)
                    : GameText.of(FaceDownVisibility.ref(gameData, target));
            
            gameLogService.append(gameData, GameLog.builder().card(castCharacteristics).text(" targets ")
                    .text(targetName).text(".").build());
            log.info("Game {} - {} cast-from-graveyard targets {}", gameData.id, spellCard.getName(), targetName);

            spellEvents.cast(gameData, castCharacteristics, gct.controllerId(), false);
            targetTriggers.checkBecomesTargetOfSpellTriggers(gameData);
        } else {
            FreeCastCostAnnouncementSupport.forgetAnnouncement(gameData, gct.cardToCast().getId());
            alternativeCostPaymentSupport.forget(gameData, gct.cardToCast().getId());
            CastOfferRounds.forget(gameData, gct.physicalCard().getId());
            UUID ownerId = gct.ownerId() != null ? gct.ownerId() : gct.controllerId();
            graveyardService.addCardToGraveyard(gameData, ownerId, gct.physicalCard());
            gameLogService.append(gameData, GameLog.cardThen(gct.cardToCast(),
                    "'s target is no longer valid. It remains in its owner's graveyard."));
            log.info("Game {} - {} cast-from-graveyard target no longer exists", gameData.id, gct.cardToCast().getName());
        }

        copySupport.flushDeferredGraveyardCastCopies(gameData);

        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    public void handleHandCastSpellTarget(GameData gameData, UUID permanentId, PermanentChoiceContext.HandCastSpellTarget hct) {
        completeHandCast(gameData, permanentId, null, hct);
    }

    /**
     * Completes a hand or command-zone cast's target choice: with {@code permanentId}, its one target; with
     * {@code targets}, every target of a spell that takes more.
     */
    private void completeHandCast(GameData gameData, UUID permanentId,
                                  PermanentChoiceContext.FreeCastTargets targets,
                                  PermanentChoiceContext.HandCastSpellTarget hct) {
        boolean multiTarget = targets != null;
        if (!multiTarget && gameData.wordOfCommandCardId != null
                && gameData.wordOfCommandCardId.equals(hct.cardToCast().getId())
                && gameData.wordOfCommandControlledPlayerId != null
                && gameData.wordOfCommandControlledPlayerId.equals(hct.controllerId())) {
            handleWordOfCommandSpellTarget(gameData, permanentId, hct);
            return;
        }

        Permanent target = multiTarget ? null : gameQueryService.findPermanentById(gameData, permanentId);
        Card graveyardTarget = multiTarget ? null : gameQueryService.findCardInGraveyardById(gameData, permanentId);
        boolean isPlayerTarget = !multiTarget && gameData.playerIds.contains(permanentId);
        boolean isPermanentOrPlayerTarget = (target != null || isPlayerTarget)
                && targetLegalityService.checkSpellTargeting(
                        gameData, hct.cardToCast(), permanentId, null, hct.controllerId(),
                        EffectResolution.needsTarget(hct.cardToCast()), hct.xValue(), false,
                        hct.castForMadnessCost())
                .isEmpty();
        boolean isGraveyardTarget = graveyardTarget != null
                && hct.spellEffects().stream()
                .anyMatch(effect -> effect.targetSpec().admits(
                        com.github.laxika.magicalvibes.model.effect.TargetPredicate.Kind.GRAVEYARD_CARD));
        if (isGraveyardTarget) {
            try {
                targetLegalityService.validateGraveyardEffectTargetOnly(
                        gameData, hct.cardToCast(), hct.spellEffects(), permanentId, hct.xValue(), hct.controllerId());
            } catch (IllegalStateException e) {
                isGraveyardTarget = false;
            }
        }
        boolean isSpellTarget = !multiTarget && isValidSpellTarget(gameData, hct.cardToCast(), hct.spellEffects(),
                permanentId, hct.controllerId(), hct.xValue());
        boolean chosenBeforePayment = gameData.freeCastTargetsChosenBeforePayment.remove(hct.cardToCast().getId());

        if (chosenBeforePayment || isPermanentOrPlayerTarget || isGraveyardTarget || isSpellTarget
                || multiTarget && freeCastTargetsLegal(gameData, hct.cardToCast(), targets)) {
            if (freeCastCostIncreaseSupport.askAfterTargets(gameData, hct.controllerId(), hct.cardToCast(),
                    hct.cardToCast().getId(), multiTarget ? targets : hct, permanentId)) {
                return;
            }
            var distribution = multiTarget ? null : hct.spellEffects().stream()
                    .filter(com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect.class::isInstance)
                    .map(com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect.class::cast)
                    .filter(effect -> effect.mode() == com.github.laxika.magicalvibes.model.effect.DivisionMode.CHOSEN)
                    .findFirst().orElse(null);
            if (distribution != null) {
                int total = amountEvaluationService.evaluate(gameData, distribution.total(),
                        com.github.laxika.magicalvibes.service.effect.AmountContext.forCasting(
                                hct.controllerId(), hct.xValue(), hct.cardToCast()));
                completeHandCastDistribution(gameData, hct, List.of(permanentId), Map.of(permanentId, total));
                return;
            }
            AlternativeCostPaymentSupport.Paid paid = alternativeCostPaymentSupport.pay(gameData, hct.controllerId(),
                    hct.cardToCast(), new GameData.AlternativeCostAfterTargetsReplay(
                            multiTarget ? targets : hct, permanentId, null, null));
            if (paid.status() == AlternativeCostPaymentSupport.Status.ASKED) {
                return;
            }
            if (paid.status() == AlternativeCostPaymentSupport.Status.UNPAYABLE) {
                abandonHandCast(gameData, hct, " can't be cast because its cost can't be paid.");
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }
            Map<UUID, Integer> damageAssignments = !multiTarget && hct.castForMadnessCost()
                    && EffectResolution.needsDamageDistribution(hct.spellEffects())
                    ? Map.of(permanentId, dealDividedDamageSupport.damageAssignedToSingleTarget(
                            gameData, hct.spellEffects(), hct.controllerId(), hct.xValue(), true))
                    : null;
            StackEntry entry = multiTarget
                    ? multiTargetEntry(hct.spellType(), hct.cardToCast(), hct.controllerId(),
                            hct.cardToCast().getName(), hct.spellEffects(), hct.xValue(), targets)
                    : new StackEntry(
                    hct.spellType(),
                    hct.cardToCast(),
                    hct.controllerId(),
                    hct.cardToCast().getName(),
                    new ArrayList<>(hct.spellEffects()),
                    hct.xValue(),
                    permanentId,
                    null,
                    damageAssignments,
                    isGraveyardTarget ? Zone.GRAVEYARD : isSpellTarget ? Zone.STACK : null,
                    null,
                    null
            );
            entry.setMadness(hct.castForMadnessCost());
            entry.setExileInsteadOfGraveyard(hct.exileInsteadOfGraveyard());
            entry.setSourceZone(hct.sourceZone());
            markAdventureCast(entry, hct);
            paid.markConvoked(entry);
            MayCastHandlerService.keepOwnerOfForeignHandCard(gameData, entry);
            if (exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(gameData, entry)) return;
            CastOfferRounds.cast(gameData, entry);
            gameData.stack.add(entry);

            gameData.recordSpellCast(hct.controllerId(), hct.cardToCast());
            if (hct.sourceZone() == Zone.COMMAND) {
                gameData.commanderTaxByCardId.merge(hct.cardToCast().getId(), 2, Integer::sum);
            }
            gameData.priorityPassedBy.clear();

            GameText targetName = multiTarget ? targetNames(gameData, targets.chosenTargets())
                    : isPlayerTarget
                    ? GameText.plain(gameData.playerIdToName.get(permanentId))
                    : isGraveyardTarget ? GameText.plain(graveyardTarget.getName())
                    : isSpellTarget || target == null ? getTargetDisplayName(gameData, permanentId)
                    : GameText.of(FaceDownVisibility.ref(gameData, target));
            gameLogService.append(gameData, GameLog.builder().card(hct.cardToCast()).text(" targets ").text(targetName)
                    .text(".").build());
            log.info("Game {} - {} cast-from-hand targets {}", gameData.id, hct.cardToCast().getName(), targetName);

            if (hct.sourceZone() == Zone.COMMAND) {
                spellEvents.cast(gameData, hct.cardToCast(), hct.controllerId(),
                        Zone.COMMAND);
            } else {
                spellEvents.cast(gameData, hct.cardToCast(), hct.controllerId(),
                        hct.castForMadnessCost() ? Zone.EXILE : Zone.HAND);
            }
            targetTriggers.checkBecomesTargetOfSpellTriggers(gameData);
            exileCastTargetSupport.resolveAfterSuccessfulCast(gameData, hct.cardToCast(), hct.controllerId(),
                    hct.sourcePermanentId(), hct.afterSuccessfulCastEffect());
        } else {
            abandonHandCast(gameData, hct, "'s target is no longer valid.");
        }

        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Abandons a hand, exile (madness) or command-zone cast whose target choice can't be completed (CR 601.2c,
     * 601.2h): nothing it recorded is paid and the card is back where it was cast from (CR 734.1). A card cast for its
     * madness cost then goes to its owner's graveyard, as it wasn't cast (CR 702.35a).
     */
    private void abandonHandCast(GameData gameData, PermanentChoiceContext.HandCastSpellTarget hct, String reason) {
        alternativeCostPaymentSupport.forget(gameData, hct.cardToCast().getId());
        String destination;
        if (hct.sourceZone() == Zone.COMMAND) {
            gameData.playerCommandZones.computeIfAbsent(hct.controllerId(), ignored -> new ArrayList<>())
                    .add(hct.cardToCast());
            destination = " It remains in the command zone.";
        } else {
            Card physicalCard = hct.physicalCard();
            UUID ownerId = physicalCard.getOwnerId() != null ? physicalCard.getOwnerId() : hct.controllerId();
            if (hct.castForMadnessCost()) {
                graveyardService.addCardToGraveyard(gameData, ownerId, physicalCard);
                destination = " It is put into the graveyard.";
            } else {
                MayCastHandlerService.returnFailedHandCastCard(gameData, ownerId, physicalCard);
                destination = " It remains in its owner's hand.";
            }
        }
        gameLogService.append(gameData, GameLog.cardThen(hct.cardToCast(), reason + destination));
        log.info("Game {} - {} cast-from-{} can't be completed", gameData.id, hct.cardToCast().getName(),
                hct.sourceZone() == Zone.COMMAND ? "command-zone" : "hand");
    }

    /**
     * Completes again the target choice of an alternative-cost cast that stopped before its payment to ask the death
     * replacements of the Lich's Duel Mastery its life payment sacrifices (CR 601.2h, CR 616.1).
     */
    public void completeTargetsAfterLifeCostAnswers(GameData gameData,
                                                    GameData.AlternativeCostAfterTargetsReplay replay) {
        switch (replay.targetChoice()) {
            case PermanentChoiceContext.HandCastSpellTarget choice when replay.targetIds() != null ->
                    completeHandCastDistribution(gameData, choice, replay.targetIds(), replay.assignments());
            case PermanentChoiceContext.HandCastSpellTarget choice ->
                    handleHandCastSpellTarget(gameData, replay.chosenId(), choice);
            case PermanentChoiceContext.GraveyardCastSpellTarget choice ->
                    handleGraveyardCastSpellTarget(gameData, replay.chosenId(), choice);
            case PermanentChoiceContext.FreeCastTargets choice -> completeFreeCastTargets(gameData, choice);
            default -> throw new IllegalStateException("Not an alternative-cost target choice: "
                    + replay.targetChoice());
        }
    }

    private void handleWordOfCommandSpellTarget(GameData gameData, UUID targetId,
                                                  PermanentChoiceContext.HandCastSpellTarget context) {
        List<Card> hand = gameData.playerHands.get(context.controllerId());
        int cardIndex = -1;
        if (hand != null) {
            for (int i = 0; i < hand.size(); i++) {
                if (hand.get(i).getId().equals(context.cardToCast().getId())) {
                    cardIndex = i;
                    break;
                }
            }
        }
        if (cardIndex < 0) {
            gameLogService.append(gameData, GameLog.cardThen(context.cardToCast(), " is no longer in hand."));
            gameData.wordOfCommandCastingCard = false;
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        gameData.priorityPassedBy.clear();
        if (!context.controllerId().equals(gameData.activePlayerId)) {
            gameData.priorityPassedBy.add(gameData.activePlayerId);
        }
        try {
            spellCastingService.playCard(gameData,
                    new Player(context.controllerId(), gameData.playerIdToName.get(context.controllerId())),
                    cardIndex, context.xValue(), targetId, Map.of(), List.of(), List.of(), false, null);
        } catch (IllegalArgumentException | IllegalStateException failure) {
            log.info("Game {} - Word of Command could not play {}: {}", gameData.id,
                    context.cardToCast().getName(), failure.getMessage());
            gameData.wordOfCommandCastingCard = false;
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        }
    }

    /**
     * Keeps the card itself as the physical card of a spell cast as its Adventure or modal double-faced back face
     * (CR 712.8c, 712.6a).
     */
    private static void markAdventureCast(StackEntry entry, PermanentChoiceContext.HandCastSpellTarget context) {
        if (context.adventurePhysicalCard() != null) {
            entry.setPhysicalCard(context.adventurePhysicalCard());
            entry.setCastWithAdventure(true);
        } else if (context.modalDoubleFacedCard() != null) {
            entry.setPhysicalCard(context.modalDoubleFacedCard());
        }
    }

    public void completeHandCastDistribution(GameData gameData, PermanentChoiceContext.HandCastSpellTarget context,
                                             List<UUID> targetIds, Map<UUID, Integer> assignments) {
        AlternativeCostPaymentSupport.Paid paid = alternativeCostPaymentSupport.pay(gameData, context.controllerId(),
                context.cardToCast(), new GameData.AlternativeCostAfterTargetsReplay(context, null,
                        List.copyOf(targetIds), Map.copyOf(assignments)));
        if (paid.status() == AlternativeCostPaymentSupport.Status.ASKED) {
            return;
        }
        if (paid.status() == AlternativeCostPaymentSupport.Status.UNPAYABLE) {
            abandonHandCast(gameData, context, " can't be cast because its cost can't be paid.");
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        StackEntry entry = new StackEntry(context.spellType(), context.cardToCast(), context.controllerId(),
                context.cardToCast().getName(), new ArrayList<>(context.spellEffects()), context.xValue(),
                null, null, assignments, null, List.of(), targetIds);
        entry.setMadness(context.castForMadnessCost());
        entry.setExileInsteadOfGraveyard(context.exileInsteadOfGraveyard());
        entry.setSourceZone(context.sourceZone());
        markAdventureCast(entry, context);
        paid.markConvoked(entry);
        MayCastHandlerService.keepOwnerOfForeignHandCard(gameData, entry);
        if (exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(gameData, entry)) return;
        CastOfferRounds.cast(gameData, entry);
        gameData.stack.add(entry);
        gameData.recordSpellCast(context.controllerId(), context.cardToCast());
        if (context.sourceZone() == Zone.COMMAND) {
            gameData.commanderTaxByCardId.merge(context.cardToCast().getId(), 2, Integer::sum);
        }
        gameData.priorityPassedBy.clear();
        spellEvents.cast(gameData, context.cardToCast(), context.controllerId(),
                context.castForMadnessCost() ? Zone.EXILE : context.sourceZone());
        targetTriggers.checkBecomesTargetOfSpellTriggers(gameData);
        exileCastTargetSupport.resolveAfterSuccessfulCast(gameData, context.cardToCast(), context.controllerId(),
                context.sourcePermanentId(), context.afterSuccessfulCastEffect());
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    public void handleOpponentChosenSpellTarget(GameData gameData, UUID chosenId,
                                                 PermanentChoiceContext.OpponentChosenSpellTarget context) {
        if (context.chosenOpponentId() == null) {
            List<UUID> validTargets = targetLegalityService.computeValidOpponentChosenTargetPermanents(
                    gameData, context.cardToCast(), context.caster().getId(), chosenId,
                    context.cast().xValue() != null ? context.cast().xValue() : 0, false);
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
                context.cast().xValue() != null ? context.cast().xValue() : 0,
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
        int xValue = context.cast().xValue() != null ? context.cast().xValue() : 0;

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

    /**
     * The exile the cast card came from, as its cast event names it: its entry as it left exile, else the permanent
     * the cast names with no copy effect.
     */
    private static ExiledCardEntry exiledFrom(ExiledCardEntry exiledEntry,
                                              PermanentChoiceContext.ExileCastSpellTarget ect) {
        if (exiledEntry != null || ect.sourcePermanentId() == null) {
            return exiledEntry;
        }
        return new ExiledCardEntry(ect.cardToCast(), null, ect.sourcePermanentId());
    }
}
