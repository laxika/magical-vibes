package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.ChooseNewTargetsForTargetSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CopyAbilityRetargetEffect;
import com.github.laxika.magicalvibes.model.effect.CopyCreatureCardInGraveyardOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.CloneService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.TargetRedirectionSupport;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import com.github.laxika.magicalvibes.service.effect.normalfx.CopySupport;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class MayCopyHandlerService {

    private final InputCompletionService inputCompletionService;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final CloneService cloneService;
    private final StateBasedActionService stateBasedActionService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final ValidTargetService validTargetService;
    private final TargetRedirectionSupport targetRedirectionSupport;
    private final com.github.laxika.magicalvibes.service.effect.normalfx.PsychicBattleSupport psychicBattleSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    public void handleCopyPermanentOnEnterChoice(GameData gameData, Player player, boolean accepted,
                                                  PendingMayAbility ability, CopyPermanentOnEnterEffect copyEffect) {
        String typeLabel = copyEffect.typeLabel();
        if (accepted) {
            if (copyEffect.cardFilter() != null) {
                List<Card> validCards = new ArrayList<>();
                for (UUID graveyardOwnerId : gameData.orderedPlayerIds) {
                    for (Card graveyardCard : gameData.playerGraveyards.getOrDefault(graveyardOwnerId, List.of())) {
                        if (predicateEvaluationService.matchesCardPredicate(
                                graveyardCard, copyEffect.cardFilter(), null, gameData, graveyardOwnerId)) {
                            validCards.add(graveyardCard);
                        }
                    }
                }
                playerInputService.beginMultiGraveyardChoice(gameData, ability.controllerId(), validCards, 1, 1,
                        "Choose a " + typeLabel + " to copy.");
                gameLogService.append(gameData, GameLog.text(
                        player.getUsername() + " accepts — choosing a " + typeLabel + " to copy."));
                log.info("Game {} - {} accepts copy {}", gameData.id, player.getUsername(), typeLabel);
                return;
            }

            // Collect valid targets (the copying permanent is NOT on the battlefield yet)
            FilterContext filterContext = FilterContext.of(gameData)
                    .withSourceControllerId(ability.controllerId())
                    .withXValue(ability.eventValue());
            List<UUID> validIds = new ArrayList<>();
            for (UUID pid : gameData.orderedPlayerIds) {
                List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
                if (battlefield == null) continue;
                for (Permanent p : battlefield) {
                    if (p.getCard().getId().equals(ability.sourceCard().getId())) continue;
                    if (!cloneService.isCopyableByOpenChoice(gameData, p)) continue;
                    if (gameQueryService.cantBeChosen(gameData, p)) continue;
                    if (predicateEvaluationService.matchesPermanentPredicate(p, copyEffect.filter(), filterContext)) {
                        validIds.add(p.getId());
                    }
                }
            }
            if (validIds.isEmpty()) {
                gameLogService.append(gameData, GameLog.textCardText(
                        "There is no " + typeLabel + " to copy. ", ability.sourceCard(), " enters without copying."));
                enterWithoutCopy(gameData);
                return;
            }
            playerInputService.beginPermanentChoice(gameData, ability.controllerId(), validIds, "Choose a " + typeLabel + " to copy.");

            String logEntry = player.getUsername() + " accepts — choosing a " + typeLabel + " to copy.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} accepts copy {}", gameData.id, player.getUsername(), typeLabel);
        } else {
            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " declines to copy a " + typeLabel + ". " , ability.sourceCard(), " enters without copying."));
            log.info("Game {} - {} declines copy {}", gameData.id, player.getUsername(), typeLabel);
            enterWithoutCopy(gameData);
        }
    }

    private void enterWithoutCopy(GameData gameData) {
        gameData.interaction.clearPermanentChoiceContext();
        cloneService.completeCloneEntry(gameData, null);
        stateBasedActionService.performStateBasedActions(gameData);

        if (!gameData.pendingMayAbilities.isEmpty()) {
            playerInputService.processNextMayAbility(gameData);
            return;
        }

        inputCompletionService.processMayAbilitiesThenAutoPassPreservingPriority(gameData);
    }

    /**
     * The answer to "you may have it enter as a copy of [a candidate card]": accepted, the candidates found now are
     * offered (graveyard cards with the graveyard prompt; exiled cards with the exiled-card prompt, a lone one taken
     * unasked); declined or with too few candidates left, it enters as itself.
     */
    public void handleCopyCreatureCardInGraveyardOnEnterChoice(
            GameData gameData, Player player, boolean accepted, PendingMayAbility ability,
            CopyCreatureCardInGraveyardOnEnterEffect copyEffect) {
        boolean exileTwo = copyEffect.exileTwoAndAddOtherPowerCounters();
        String zone = copyEffect.choosesFromExile() ? "in exile" : "from a graveyard";
        if (accepted) {
            List<Card> candidates = cloneService.copyCandidates(gameData, ability.controllerId(), copyEffect).stream()
                    .map(SubjectResolutionService.LocatedCard::card)
                    .toList();
            int requiredCards = exileTwo ? 2 : 1;
            if (copyEffect.choosesFromExile() && candidates.size() == 1) {
                finishCloneEntryFromCard(gameData, candidates.getFirst());
                return;
            }
            if (copyEffect.choosesFromExile() && candidates.size() > 1) {
                gameLogService.append(gameData, GameLog.text(
                        player.getUsername() + " accepts — choosing a creature card in exile to copy."));
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ExiledCreatureCopyChoice(
                        ability.controllerId(), null,
                        candidates.stream().map(Card::getId).toList(),
                        ability.sourceCard().getName()));
                return;
            }
            if (candidates.size() >= requiredCards) {
                playerInputService.beginMultiGraveyardChoice(
                        gameData, ability.controllerId(), candidates, requiredCards, requiredCards,
                        exileTwo
                                ? "Choose two creature cards from graveyards."
                                : "Choose a creature card in a graveyard to copy.");
                gameLogService.append(gameData, GameLog.text(
                        player.getUsername() + (exileTwo
                                ? " accepts — choosing two creature cards from graveyards."
                                : " accepts — choosing a creature card in a graveyard to copy.")));
                return;
            }
        }

        String message = accepted
                ? player.getUsername() + (exileTwo
                        ? " has fewer than two creature cards to exile; it enters without copying."
                        : " has no creature card to copy; it enters without copying.")
                : player.getUsername() + " declines to copy a creature card " + zone + ". ";
        gameLogService.append(gameData, GameLog.textCardText(message, ability.sourceCard(), " enters without copying."));
        finishCloneEntryWithoutFurtherChoice(gameData);
    }

    /** Whether {@code cardId} is still a candidate of the open "enter as a copy of a card" choice. */
    public boolean isOpenCardCopyCandidate(GameData gameData, UUID cardId) {
        return cloneService.isCopyCandidate(gameData, gameData.cloneOperation.controllerId, cardId,
                gameData.cloneOperation.graveyardCopyEffect);
    }

    public void finishCloneEntryWithoutFurtherChoice(GameData gameData) {
        cloneService.completeCloneEntry(gameData, null);
        finishCloneEntry(gameData);
    }

    public void finishCloneEntryFromCard(GameData gameData, Card targetCard) {
        cloneService.completeCloneEntryFromCard(gameData, targetCard);
        finishCloneEntry(gameData);
    }

    private void finishCloneEntry(GameData gameData) {
        stateBasedActionService.performStateBasedActions(gameData);

        if (!gameData.pendingMayAbilities.isEmpty()) {
            playerInputService.processNextMayAbility(gameData);
            return;
        }

        inputCompletionService.processMayAbilitiesThenAutoPassPreservingPriority(gameData);
    }

    public void handleCopySpellRetargetChoice(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        if (!accepted) {
            String logEntry = player.getUsername() + " keeps the original targets for the copy.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} declines to retarget copy", gameData.id, player.getUsername());

            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // The copy normally waits off the stack until its targets are decided (CR 707.10c).
        UUID copyCardId = ability.targetCardId();
        StackEntry copyEntry = CopySupport.findStagedOrStackEntry(gameData, copyCardId);

        if (copyEntry == null) {
            log.info("Game {} - Copy no longer on stack for retarget", gameData.id);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        Card copiedCard = copyEntry.getTargetingCard();
        if (!copyEntry.isNonTargeting() && psychicBattleSupport.targetIds(copyEntry).size() > 1) {
            // CR 115.7d: each target may be left unchanged or changed independently.
            if (!psychicBattleSupport.beginEachTargetChoice(gameData, copyEntry, ability.controllerId(), 0, null)) {
                gameLogService.append(gameData, GameLog.text("No valid targets available for the copy."));
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            }
            return;
        }
        List<UUID> validTargets = copyEntry.isNonTargeting() ? List.of()
                : psychicBattleSupport.legalTargetsIncludingCurrent(gameData, copyEntry);

        if (validTargets.isEmpty()) {
            String logEntry = "No valid targets available for the copy.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - No valid targets for copy retarget", gameData.id);

            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.SpellRetarget(copyCardId, 0));
        playerInputService.beginPermanentChoice(gameData, ability.controllerId(), validTargets,
                "Choose a new target for the copy of " + copiedCard.getName() + ".");
    }

    /**
     * "You may choose new targets for the copy" of an activated or triggered ability (CR 707.10c). The legal targets
     * are recomputed for the copy, which is still staged off the stack
     * ({@link ValidTargetService#computeNewTargetsForAbility}): from the activated ability {@code retarget} names (Rings
     * of Brighthearth), else from the copy's own effects (Strionic Resonator); then the
     * {@link PermanentChoiceContext.SpellRetarget} flow applies the chosen target.
     */
    public void handleCopyAbilityRetargetChoice(GameData gameData, Player player, boolean accepted,
                                                PendingMayAbility ability, CopyAbilityRetargetEffect retarget) {
        if (!accepted) {
            gameLogService.append(gameData, GameLog.text(
                    player.getUsername() + " keeps the original target for the copy."));
            log.info("Game {} - {} declines to retarget an ability copy", gameData.id, player.getUsername());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // The copy waits off the stack until its targets are decided (CR 707.10c).
        UUID copyCardId = ability.targetCardId();
        StackEntry copyEntry = CopySupport.findStagedOrStackEntry(gameData, copyCardId);
        if (copyEntry == null) {
            log.info("Game {} - Ability copy no longer staged or on the stack for retarget", gameData.id);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        ValidTargetsResponse valid = validTargetService.computeNewTargetsForAbility(gameData, copyEntry,
                retarget == null ? null : retarget.ability(), ability.controllerId());
        List<UUID> validTargets = valid.allTargetIds();

        if (validTargets.isEmpty()) {
            gameLogService.append(gameData, GameLog.text("No valid new targets available for the copy."));
            log.info("Game {} - No valid targets for ability copy retarget", gameData.id);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.SpellRetarget(copyCardId));
        playerInputService.beginPermanentChoice(gameData, ability.controllerId(), validTargets,
                GameText.builder().text("Choose a new target for the copy of ")
                        .ref(FaceDownVisibility.ref(gameData, copyEntry)).text("'s ability.").build());
    }

    public void handleRedirectRetargetChoice(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        // Find the target spell on the stack
        UUID spellCardId = ability.targetCardId();
        StackEntry targetSpellEntry = null;
        for (StackEntry se : gameData.stack) {
            if (se.isIdentifiedBy(spellCardId)) {
                targetSpellEntry = se;
                break;
            }
        }

        String spellName = targetSpellEntry != null
                ? FaceDownVisibility.ref(gameData, targetSpellEntry).renderPublic() : "spell";

        if (!accepted) {
            String logEntry = player.getUsername() + " declines to change targets for " + spellName + ".";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} declines to redirect spell targets", gameData.id, player.getUsername());

            // Declining to change one target leaves the rest of the targets to be offered (CR 115.7d).
            boolean mustChangeAll = ability.effects().stream().anyMatch(effect ->
                    effect instanceof ChooseNewTargetsForTargetSpellEffect retarget && retarget.mustChangeAllTargets());
            if (!mustChangeAll && targetSpellEntry != null
                    && psychicBattleSupport.queueNextChoice(gameData, ability.sourceCard(), ability.controllerId(),
                    targetSpellEntry.getTargetableId(), 1, null)) {
                playerInputService.processNextMayAbility(gameData);
                return;
            }
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (targetSpellEntry == null) {
            log.info("Game {} - Target spell no longer on stack for redirect", gameData.id);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        Card spellCard = targetSpellEntry.getCard();
        boolean requireAllChanges = ability.effects().stream().anyMatch(effect ->
                effect instanceof ChooseNewTargetsForTargetSpellEffect retarget && retarget.mustChangeAllTargets());
        // A spell that stopped having targets as it became a copy of a card has its target chosen anew from every
        // legal target (Transcantation's ruling).
        boolean anew = ability.effects().stream().anyMatch(effect ->
                effect instanceof ChooseNewTargetsForTargetSpellEffect retarget && retarget.anew());
        if (!requireAllChanges && !anew) {
            psychicBattleSupport.beginPermanentChoice(gameData, ability.sourceCard(), ability.controllerId(),
                    targetSpellEntry.getTargetableId(), 0, null);
            if (!gameData.interaction.isAwaitingInput()) {
                if (psychicBattleSupport.queueNextChoice(gameData, ability.sourceCard(), ability.controllerId(),
                        targetSpellEntry.getTargetableId(), 1, null)) {
                    playerInputService.processNextMayAbility(gameData);
                } else {
                    inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                }
            }
            return;
        }
        int targetCount = psychicBattleSupport.targetIds(targetSpellEntry).size();
        // The first new target is offered only when every later target can change too and the new targets are legal
        // together (CR 115.7a).
        List<UUID> validTargets = anew && !requireAllChanges
                ? targetRedirectionSupport.collectValidTargetsIncludingCurrent(gameData, targetSpellEntry)
                : psychicBattleSupport.collectAllChangeAlternatives(gameData, targetSpellEntry, List.of());

        if (validTargets.isEmpty()) {
            gameLogService.append(gameData, GameLog.textCardText("No valid new targets for ", spellCard, "."));
            log.info("Game {} - No valid targets for redirect retarget", gameData.id);

            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        Integer targetIndex = targetCount > 0 ? 0 : null;
        gameData.interaction.setPermanentChoiceContext(
                new PermanentChoiceContext.SpellRetarget(spellCardId, targetIndex,
                        requireAllChanges && targetCount > 1 ? List.of() : null,
                        ability.controllerId()));
        playerInputService.beginPermanentChoice(gameData, ability.controllerId(), validTargets,
                GameText.builder().text("Choose a new target for ")
                        .ref(FaceDownVisibility.ref(gameData, targetSpellEntry)).text(".").build());
    }
}
