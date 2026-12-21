package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.service.input.PlayerInputService;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibraryBottomReorderRequest;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.WarpWorldAuraChoiceRequest;
import com.github.laxika.magicalvibes.model.WarpWorldEnchantmentPlacement;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ControlEnchantedCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.LegendRuleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class WarpWorldService {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final LegendRuleService legendRuleService;
    private final CreatureControlService creatureControlService;
    private final com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;

    public void beginNextPendingLibraryBottomReorder(GameData gameData) {
        LibraryBottomReorderRequest request = gameData.pendingLibraryBottomReorders.pollFirst();
        if (request == null) {
            return;
        }

        UUID playerId = request.playerId();
        List<Card> cards = request.cards();
        if (cards == null || cards.size() <= 1) {
            if (cards != null && cards.size() == 1) {
                gameData.playerDecks.get(playerId).add(cards.getFirst());
            }
            beginNextPendingLibraryBottomReorder(gameData);
            return;
        }

        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryReorder(
                playerId, cards, true, playerId,
                "Put these cards on the bottom of your library in any order (first chosen will be closest to the top)."));

        String logMsg = gameData.playerIdToName.get(playerId) + " orders cards for the bottom of their library.";
        gameLogService.append(gameData, GameLog.text(logMsg));
    }

    public void beginNextPendingWarpWorldAuraChoice(GameData gameData) {
        WarpWorldAuraChoiceRequest request = gameData.warpWorldOperation.pendingAuraChoices.pollFirst();
        if (request == null) {
            return;
        }

        gameData.interaction.setPendingAuraCard(request.auraCard());
        // What a Warp World Aura enchants is chosen by the game rule (CR 303.4f), not by Warp World.
        playerInputService.beginRulePermanentChoice(
                gameData,
                request.controllerId(),
                request.validTargetIds(),
                new PermanentChoiceContext.PendingAuraPlacement(),
                "Choose a permanent for " + request.auraCard().getName() + " to enchant."
        );
    }

    public void placePendingWarpWorldEnchantments(GameData gameData) {
        Set<CardType> enterTappedTypes = java.util.EnumSet.noneOf(CardType.class);
        enterTappedTypes.addAll(gameData.warpWorldOperation.enterTappedTypesSnapshot);
        enterTappedTypes.addAll(battlefieldEntryService.snapshotEnterTappedTypes(gameData));
        // Warp World's enchantment group is its own simultaneous event, separate from the earlier
        // artifact/creature/land group: these enchantments do see that group, but not each other
        // (CR 614.12).
        List<Permanent> batch = new ArrayList<>();
        List<WarpWorldEnchantmentPlacement> placements = List.copyOf(gameData.warpWorldOperation.pendingEnchantmentPlacements);
        for (WarpWorldEnchantmentPlacement placement : placements) {
            UUID controllerId = placement.controllerId();
            Card card = placement.card();
            Permanent permanent = new Permanent(card);
            if (placement.attachmentTargetId() != null) {
                permanent.setAttachedTo(placement.attachmentTargetId());
            }
            battlefieldEntryService.putPermanentOntoBattlefield(
                    gameData, controllerId, permanent, enterTappedTypes, batch);
            batch.add(permanent);

            if (placement.attachmentTargetId() != null) {
                CardEffect controlEffect = card.getStaticEffects().stream()
                        .filter(e -> e instanceof ControlEnchantedCreatureEffect)
                        .findFirst()
                        .orElse(null);
                if (controlEffect != null) {
                    Permanent target = gameQueryService.findPermanentById(gameData, placement.attachmentTargetId());
                    if (target != null) {
                        creatureControlService.applyControlEffect(gameData, controllerId, target,
                                controlEffect, Duration.WHILE_ATTACHED,
                                permanent.getId(), card.getName());
                    }
                }
            }
        }
        gameData.warpWorldOperation.pendingEnchantmentPlacements.clear();
        for (WarpWorldEnchantmentPlacement placement : placements) {
            battlefieldEntryService.processCreatureETBEffects(gameData, placement.controllerId(), placement.card(), null, false);
        }
    }

    public void finalizePendingWarpWorld(GameData gameData) {
        if (gameData.warpWorldOperation.sourceName == null) {
            return;
        }

        if (!gameData.interaction.isAwaitingInput() && gameData.warpWorldOperation.needsLegendChecks) {
            for (UUID playerId : gameData.orderedPlayerIds) {
                legendRuleService.checkLegendRule(gameData, playerId);
            }
        }

        gameLogService.append(gameData, GameLog.text(gameData.warpWorldOperation.sourceName + " shuffles all permanents into libraries and warps the world."));

        gameData.warpWorldOperation.pendingAuraChoices.clear();
        gameData.warpWorldOperation.pendingEnchantmentPlacements.clear();
        gameData.warpWorldOperation.enterTappedTypesSnapshot.clear();
        gameData.warpWorldOperation.needsLegendChecks = false;
        gameData.warpWorldOperation.sourceName = null;
    }
}
