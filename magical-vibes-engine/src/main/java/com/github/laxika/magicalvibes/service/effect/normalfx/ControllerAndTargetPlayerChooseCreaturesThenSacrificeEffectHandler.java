package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.effect.AsksDeathReplacementsFirst;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingForcedSacrifice;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ControllerAndTargetPlayerChooseCreaturesThenSacrificeEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Resolves Malik's private creature choices and simultaneous sacrifice. */
@Component
@RequiredArgsConstructor
public class ControllerAndTargetPlayerChooseCreaturesThenSacrificeEffectHandler
        implements NormalEffectHandlerBean, AsksDeathReplacementsFirst {

    private final DestructionSupport destructionSupport;
    private final GameQueryService gameQueryService;
    private final PlayerInputService playerInputService;
    private final PermanentRemovalService permanentRemovalService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ControllerAndTargetPlayerChooseCreaturesThenSacrificeEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        UUID targetPlayerId = entry.getTargetId();
        if (targetPlayerId == null || !gameData.playerIds.contains(targetPlayerId)
                || !gameQueryService.canEffectCauseSacrifice(gameData, targetPlayerId, controllerId)) {
            return;
        }

        List<UUID> creatureIds = destructionSupport.collectCreatureIds(gameData, targetPlayerId,
                permanent -> !gameQueryService.cantBeChosenToSacrifice(gameData, permanent));
        if (creatureIds.isEmpty()) {
            return;
        }
        if (creatureIds.size() == 1) {
            completeAfterChoices(gameData, creatureIds);
            return;
        }

        List<PendingForcedSacrifice> choosers = List.of(
                new PendingForcedSacrifice(controllerId, 1, creatureIds),
                new PendingForcedSacrifice(targetPlayerId, 1, creatureIds));
        beginNextChoice(gameData, choosers, List.of(), entry);
    }

    /** Completes one private choice and prompts the other player, if needed. */
    public void completeChoice(GameData gameData, List<UUID> permanentIds,
                               MultiPermanentChoiceContext.ControllerAndTargetPlayerChooseCreaturesThenSacrifice context) {
        List<UUID> allChoices = new ArrayList<>(context.accumulatedSacrificeIds());
        allChoices.addAll(permanentIds);

        if (!context.remainingChoosers().isEmpty()) {
            beginNextChoice(gameData, context.remainingChoosers(), allChoices, context.resolvingEntry());
            return;
        }

        logRevealedChoices(gameData, context.resolvingEntry(), allChoices);
        completeAfterChoices(gameData, allChoices);
    }

    private void beginNextChoice(GameData gameData, List<PendingForcedSacrifice> choosers,
                                 List<UUID> accumulatedChoices, StackEntry resolvingEntry) {
        PendingForcedSacrifice next = choosers.getFirst();
        List<PendingForcedSacrifice> remaining = List.copyOf(choosers.subList(1, choosers.size()));
        playerInputService.beginMultiPermanentChoice(gameData, next.playerId(), next.validPermanentIds(), 1,
                new MultiPermanentChoiceContext.ControllerAndTargetPlayerChooseCreaturesThenSacrifice(
                        remaining, accumulatedChoices, resolvingEntry),
                "Secretly choose a creature the target player controls to be sacrificed.");
    }

    /**
     * "Then those choices are revealed": the controller's choice and the target player's, in the order they were made.
     */
    private void logRevealedChoices(GameData gameData, StackEntry entry, List<UUID> choices) {
        if (entry == null || choices.size() != 2) {
            return;
        }
        Permanent controllerChoice = gameQueryService.findPermanentById(gameData, choices.get(0));
        Permanent targetChoice = gameQueryService.findPermanentById(gameData, choices.get(1));
        if (controllerChoice == null || targetChoice == null) {
            return;
        }
        gameLogService.append(gameData, GameLog.builder()
                .text(gameData.playerIdToName.get(entry.getControllerId()) + " chose ")
                .ref(FaceDownVisibility.ref(gameData, controllerChoice))
                .text(" and " + gameData.playerIdToName.get(entry.getTargetId()) + " chose ")
                .ref(FaceDownVisibility.ref(gameData, targetChoice)).text(".").build());
    }

    private void completeAfterChoices(GameData gameData, List<UUID> permanentIds) {
        List<UUID> distinctIds = permanentIds.stream().distinct().toList();
        if (!distinctIds.isEmpty()) {
            destructionSupport.performSimultaneousSacrifice(gameData, distinctIds);
            permanentRemovalService.removeOrphanedAuras(gameData);
        }
    }
}
