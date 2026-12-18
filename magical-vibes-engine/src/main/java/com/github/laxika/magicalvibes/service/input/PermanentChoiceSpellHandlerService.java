package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.CopySupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PsychicBattleSupport;
import com.github.laxika.magicalvibes.service.spell.CastTargetSupport;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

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
    private final TargetTriggers targetTriggers;
    private final PlayerInputService playerInputService;
    private final InputCompletionService inputCompletionService;
    private final PsychicBattleSupport psychicBattleSupport;
    private final SpellCastingService spellCastingService;
    private final CastSessionService castSessionService;
    private final TargetLegalityService targetLegalityService;
    @Autowired
    @Lazy
    private CastTargetSupport castTargetSupport;

    public PermanentChoiceSpellHandlerService(GameQueryService gameQueryService,
                                              GameLogService gameLogService,
                                              TargetTriggers targetTriggers,
                                              PlayerInputService playerInputService,
                                              @Lazy InputCompletionService inputCompletionService,
                                              PsychicBattleSupport psychicBattleSupport,
                                              @Lazy SpellCastingService spellCastingService,
                                              @Lazy CastSessionService castSessionService,
                                              TargetLegalityService targetLegalityService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.targetTriggers = targetTriggers;
        this.playerInputService = playerInputService;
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
     * chosen ({@link CastTargetSupport}): the cast session's target step is answered with the whole list.
     */
    public void completeFreeCastTargets(GameData gameData, PermanentChoiceContext.FreeCastTargets targets) {
        if (!(targets.castChoice() instanceof PermanentChoiceContext.CastStepTargets cst)) {
            throw new IllegalStateException("Not a free-cast target choice: " + targets.castChoice());
        }
        castSessionService.answerTargets(gameData, targets.chosenTargets(), false, cst);
    }

    /** Takes the next target of a free cast that takes more than one, chosen one at a time. */
    public void handleFreeCastTarget(GameData gameData, UUID targetId, PermanentChoiceContext.FreeCastTargets targets) {
        castTargetSupport.answerTarget(gameData, targetId, targets);
    }

    /** Takes the one target of a spell its caster announces as the engine asks ({@link CastSessionService}). */
    public void handleCastStepTarget(GameData gameData, UUID targetId,
                                     PermanentChoiceContext.CastStepTargets context) {
        castSessionService.answerTargets(gameData, List.of(targetId), true, context);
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
