package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.CopySupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PsychicBattleSupport;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A target chosen for a spell or ability that is already on the stack or is being cast, one target at a time:
 * <ul>
 *   <li>a new target for a spell or ability whose targets are changed (Redirect, Wild Ricochet, a copy choosing new
 *       targets, Psychic Battle's winner): the target is replaced and becomes-target abilities trigger, then the next
 *       target is asked for or the parked resolution goes on ({@link Epilogue#MAY_THEN_AUTO_PASS});</li>
 *   <li>a target of a spell whose text says an opponent chooses it: the caster first chooses the opponent, who then
 *       chooses the target; once every target is chosen the cast goes on ({@link Epilogue#MAY_THEN_AUTO_PASS} unless the cast asked something more).</li>
 * </ul>
 * An answer that asks for the flow's next target or opponent ends with {@link Epilogue#PUBLISH_STATE}; one whose
 * becomes-target abilities asked something ends there ({@link Epilogue#NONE}). An opponent with no legal target left
 * to choose, or a target the chosen opponent may not choose, is refused and the prompt stays.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SpellTargetChoiceContinuation implements PermanentChoiceContinuation<PermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final TargetTriggers targetTriggers;
    private final PlayerInputService playerInputService;
    private final PsychicBattleSupport psychicBattleSupport;
    private final TargetLegalityService targetLegalityService;
    private final ObjectProvider<SpellCastingService> spellCastingService;

    @Override
    public Set<Class<? extends PermanentChoiceContext>> contextTypes() {
        return Set.of(PermanentChoiceContext.SpellRetarget.class,
                PermanentChoiceContext.PsychicBattleRetarget.class,
                PermanentChoiceContext.OpponentChosenSpellTarget.class,
                PermanentChoiceContext.OpponentChosenSpellTargets.class);
    }

    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        switch (context) {
            case PermanentChoiceContext.OpponentChosenSpellTarget ctx -> checkOpponentChosenTarget(gameData, chosenId,
                    ctx);
            case PermanentChoiceContext.OpponentChosenSpellTargets ctx -> checkOpponentChosenTargets(gameData,
                    chosenId, ctx);
            default -> {
            }
        }
    }

    private void checkOpponentChosenTarget(GameData gameData, UUID chosenId,
                                           PermanentChoiceContext.OpponentChosenSpellTarget context) {
        if (context.chosenOpponentId() == null) {
            if (validOpponentChosenTargets(gameData, chosenId, context).isEmpty()) {
                throw new IllegalStateException("No legal creature target remains");
            }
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
    }

    private List<UUID> validOpponentChosenTargets(GameData gameData, UUID opponentId,
                                                  PermanentChoiceContext.OpponentChosenSpellTarget context) {
        return targetLegalityService.computeValidOpponentChosenTargetPermanents(
                gameData, context.cardToCast(), context.caster().getId(), opponentId,
                context.cast().request().xValue(), false);
    }

    private void checkOpponentChosenTargets(GameData gameData, UUID chosenId,
                                            PermanentChoiceContext.OpponentChosenSpellTargets context) {
        if (context.chosenOpponentId() == null) {
            if (validGroupTargets(gameData, chosenId, context).isEmpty()) {
                throw new IllegalStateException("No legal target remains");
            }
            return;
        }
        if (!validGroupTargets(gameData, context.chosenOpponentId(), context).contains(chosenId)) {
            throw new IllegalStateException("Invalid target");
        }
        int nextTargetIndex = context.nextTargetIndex() + 1;
        if (nextTargetIndex < context.cardToCast().getOpponentChosenSpellTargetIndices().size()
                && validNextOpponents(gameData, nextTargetIndex, context).isEmpty()) {
            throw new IllegalStateException("No legal opponent can choose a target");
        }
    }

    /** The permanents {@code opponentId} may choose for the target {@code context} asks for next. */
    private List<UUID> validGroupTargets(GameData gameData, UUID opponentId,
                                         PermanentChoiceContext.OpponentChosenSpellTargets context) {
        Card card = context.cardToCast();
        int targetPosition = card.getOpponentChosenSpellTargetIndices().get(context.nextTargetIndex());
        return targetLegalityService.computeValidOpponentChosenTargetGroupPermanents(gameData, card,
                context.caster().getId(), opponentId, targetGroupIndexForPosition(card, targetPosition),
                context.cast().request().xValue(), false);
    }

    /** The opponents who may choose the target at {@code nextTargetIndex}. */
    private List<UUID> validNextOpponents(GameData gameData, int nextTargetIndex,
                                          PermanentChoiceContext.OpponentChosenSpellTargets context) {
        Card card = context.cardToCast();
        int nextTargetPosition = card.getOpponentChosenSpellTargetIndices().get(nextTargetIndex);
        return targetLegalityService.computeValidOpponentChosenTargetGroupPlayers(gameData, card,
                context.caster().getId(), targetGroupIndexForPosition(card, nextTargetPosition),
                context.cast().request().xValue(), false);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        return switch (context) {
            case PermanentChoiceContext.SpellRetarget ctx -> retarget(gameData, chosenId, ctx);
            case PermanentChoiceContext.PsychicBattleRetarget ctx -> psychicBattleRetarget(gameData, chosenId, ctx);
            case PermanentChoiceContext.OpponentChosenSpellTarget ctx -> opponentChosenTarget(gameData, chosenId, ctx);
            case PermanentChoiceContext.OpponentChosenSpellTargets ctx ->
                    opponentChosenTargets(gameData, chosenId, ctx);
            default -> throw new IllegalStateException("Not a spell target choice: " + context);
        };
    }

    private Epilogue retarget(GameData gameData, UUID permanentId, PermanentChoiceContext.SpellRetarget retarget) {
        // A spell copy choosing its new targets is not on the stack yet (CR 707.10c).
        StackEntry targetSpell = CopySupport.findStagedOrStackEntry(gameData, retarget.spellCardId());
        if (targetSpell == null) {
            log.info("Game {} - Target spell no longer on stack for retarget", gameData.id);
            return Epilogue.MAY_THEN_AUTO_PASS;
        }
        if (retarget.chooseEachTarget() && retarget.targetIndex() != null) {
            List<UUID> currentTargets = psychicBattleSupport.targetIds(targetSpell);
            if (retarget.targetIndex() < currentTargets.size()
                    && currentTargets.get(retarget.targetIndex()).equals(permanentId)) {
                return psychicBattleSupport.beginEachTargetChoice(gameData, targetSpell, retarget.chooserId(),
                        retarget.targetIndex() + 1, retarget.startTargets())
                        ? Epilogue.PUBLISH_STATE : Epilogue.MAY_THEN_AUTO_PASS;
            }
        }
        if (retarget.replacementTargets() != null) {
            List<UUID> replacements = new ArrayList<>(retarget.replacementTargets());
            replacements.add(permanentId);
            int targetCount = targetSpell.getDeclaredTargetIds().size();
            if (replacements.size() < targetCount) {
                List<UUID> candidates = psychicBattleSupport.collectAllChangeAlternatives(
                        gameData, targetSpell, replacements);
                if (candidates.isEmpty()) {
                    return Epilogue.MAY_THEN_AUTO_PASS;
                }
                gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.SpellRetarget(
                        retarget.spellCardId(), replacements.size(), List.copyOf(replacements),
                        retarget.chooserId()));
                playerInputService.beginPermanentChoice(gameData, retarget.chooserId(), candidates,
                        GameText.builder().text("Choose the next new target for ")
                                .ref(FaceDownVisibility.ref(gameData, targetSpell)).text(".").build());
                return Epilogue.PUBLISH_STATE;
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
        if (gameData.interaction.isAwaitingInput()) {
            return Epilogue.NONE;
        }
        if (retarget.chooseEachTarget() && retarget.targetIndex() != null
                && psychicBattleSupport.beginEachTargetChoice(gameData, targetSpell, retarget.chooserId(),
                retarget.targetIndex() + 1, retarget.startTargets())) {
            return Epilogue.PUBLISH_STATE;
        }
        // Resume any remaining effects on the retargeting spell/ability that were paused for this
        // async retarget (e.g. Wild Ricochet's "Then copy that spell" after retargeting the original).
        // For flows with nothing left to resolve this is a no-op that falls through to auto-pass.
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue psychicBattleRetarget(GameData gameData, UUID permanentId,
                                           PermanentChoiceContext.PsychicBattleRetarget retarget) {
        StackEntry targetSpell = psychicBattleSupport.findTargetEntry(gameData, retarget.spellCardId());
        if (targetSpell == null) {
            return Epilogue.MAY_THEN_AUTO_PASS;
        }

        psychicBattleSupport.replaceTarget(targetSpell, retarget.targetIndex(), permanentId);
        gameLogService.append(gameData, GameLog.builder().ref(FaceDownVisibility.ref(gameData, targetSpell))
                .text(" now targets ").text(getTargetDisplayName(gameData, permanentId)).text(".").build());

        boolean nextChoiceQueued = psychicBattleSupport.queueNextChoice(
                gameData, retarget.sourceCard(), retarget.controllerId(),
                retarget.spellCardId(), retarget.targetIndex() + 1, retarget.startTargets());

        fireBecomesTargetTriggersUnlessStaged(gameData, targetSpell);
        if (gameData.interaction.isAwaitingInput()) {
            return Epilogue.NONE;
        }
        if (nextChoiceQueued) {
            playerInputService.processNextMayAbility(gameData);
            return Epilogue.PUBLISH_STATE;
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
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

    private Epilogue opponentChosenTarget(GameData gameData, UUID chosenId,
                                          PermanentChoiceContext.OpponentChosenSpellTarget context) {
        if (context.chosenOpponentId() == null) {
            gameData.interaction.setPermanentChoiceContext(
                    new PermanentChoiceContext.OpponentChosenSpellTarget(context.cardToCast(), context.cast(), chosenId));
            playerInputService.beginPermanentChoice(gameData, chosenId,
                    validOpponentChosenTargets(gameData, chosenId, context),
                    "Choose a creature for " + context.cardToCast().getName() + ".");
            return Epilogue.PUBLISH_STATE;
        }
        spellCastingService.getObject().playCardAfterOpponentChosenTarget(
                gameData, context.cast(), chosenId, context.chosenOpponentId());
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue opponentChosenTargets(GameData gameData, UUID chosenId,
                                           PermanentChoiceContext.OpponentChosenSpellTargets context) {
        Card card = context.cardToCast();
        if (context.chosenOpponentId() == null) {
            gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.OpponentChosenSpellTargets(
                    card, context.cast(), context.selectedTargets(), context.nextTargetIndex(), chosenId));
            playerInputService.beginPermanentChoice(gameData, chosenId, validGroupTargets(gameData, chosenId, context),
                    "Choose a target for " + card.getName() + ".");
            return Epilogue.PUBLISH_STATE;
        }

        int targetPosition = card.getOpponentChosenSpellTargetIndices().get(context.nextTargetIndex());
        Map<Integer, UUID> selectedTargets = new HashMap<>(context.selectedTargets());
        selectedTargets.put(targetPosition, chosenId);
        int nextTargetIndex = context.nextTargetIndex() + 1;
        if (nextTargetIndex < card.getOpponentChosenSpellTargetIndices().size()) {
            gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.OpponentChosenSpellTargets(
                    card, context.cast(), selectedTargets, nextTargetIndex, null));
            playerInputService.beginPermanentChoice(gameData, context.caster().getId(),
                    validNextOpponents(gameData, nextTargetIndex, context),
                    "Choose an opponent to choose a target for " + card.getName() + ".");
            return Epilogue.PUBLISH_STATE;
        }

        List<UUID> targetIds = new ArrayList<>();
        for (int positionIndex = 0; positionIndex < card.getMultiTargetFilters().size(); positionIndex++) {
            UUID targetId = selectedTargets.get(positionIndex);
            if (targetId == null) {
                throw new IllegalStateException("Missing spell target");
            }
            targetIds.add(targetId);
        }
        spellCastingService.getObject().playCardAfterOpponentChosenTargets(gameData, context.cast(), targetIds);
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.MAY_THEN_AUTO_PASS;
    }

    private static int targetGroupIndexForPosition(Card card, int positionIndex) {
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

        if (gameData.findExiledCard(targetId) != null) {
            return GameText.of(FaceDownVisibility.exiledRef(gameData, targetId));
        }

        return GameText.plain(targetId.toString());
    }
}
