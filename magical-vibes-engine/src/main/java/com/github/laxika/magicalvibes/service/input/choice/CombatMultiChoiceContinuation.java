package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.LibraryBottomReorderRequest;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.combat.CombatResult;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import com.github.laxika.magicalvibes.service.combat.block.CombatBlockService;
import com.github.laxika.magicalvibes.service.effect.normalfx.PutAttackingCreaturesOnTopOrBottomOfLibraryEffectHandler;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Attacking and blocking creatures chosen around combat:
 * <ul>
 *   <li>Camouflage's piles of blockers, which then block (the combat goes on with the result);</li>
 *   <li>the creatures an attacker enlists, which then go on declaring attackers (the combat goes on with the result,
 *       after state-based actions);</li>
 *   <li>the permanents an attacker returns to hand as an attack cost: exactly as many as the cost asks, each still
 *       theirs;</li>
 *   <li>Aetherspouts's attacking creatures each owner puts on top of their library, the rest of theirs on the bottom:
 *       the next owner is asked, and once the last has answered they are all put there;</li>
 *   <li>Oracle en-Vec's creatures that must attack during their controller's next turn.</li>
 * </ul>
 * The combat choices end with the combat going on and the next prompt with that prompt ({@link Epilogue#NONE}); the
 * attack cost and the attack restriction keep the priority passes after state-based actions, Aetherspouts's last
 * answer checks state-based actions.
 */
@Component
@RequiredArgsConstructor
public class CombatMultiChoiceContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final StateBasedActionService stateBasedActionService;
    private final TurnProgressionService turnProgressionService;
    private final CombatBlockService combatBlockService;
    private final CombatAttackService combatAttackService;
    private final PutAttackingCreaturesOnTopOrBottomOfLibraryEffectHandler putAttackingCreaturesOnLibraryHandler;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.CamouflagePileChoice.class,
                MultiPermanentChoiceContext.Enlistment.class,
                MultiPermanentChoiceContext.ReturnToHandAttackCost.class,
                MultiPermanentChoiceContext.PutAttackingCreaturesOnLibrary.class,
                MultiPermanentChoiceContext.ChooseCreaturesToAttackNextTurn.class);
    }

    /**
     * An attack cost is paid only with the attacker's own permanents: one that left or changed control since the
     * prompt makes the answer illegal.
     */
    @Override
    public void validate(GameData gameData, Player player, MultiPermanentChoiceContext context,
                         List<UUID> permanentIds) {
        if (context instanceof MultiPermanentChoiceContext.ReturnToHandAttackCost
                && !allControlledBy(gameData, player.getId(), permanentIds)) {
            throw new IllegalStateException("A selected permanent is no longer controlled by the attacker");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        return switch (context) {
            case MultiPermanentChoiceContext.CamouflagePileChoice ctx -> {
                turnProgressionService.handleCombatResult(
                        combatBlockService.completeCamouflagePileChoice(gameData, ctx, permanentIds), gameData);
                yield Epilogue.NONE;
            }
            case MultiPermanentChoiceContext.Enlistment ctx -> {
                CombatResult result = combatAttackService.completeEnlistmentChoice(gameData, permanentIds, ctx);
                if (result != null) {
                    stateBasedActionService.performStateBasedActions(gameData);
                    if (gameData.status == GameStatus.RUNNING) {
                        turnProgressionService.handleCombatResult(result, gameData);
                    }
                }
                yield Epilogue.NONE;
            }
            case MultiPermanentChoiceContext.ReturnToHandAttackCost ignored -> {
                returnToHand(gameData, player.getId(), permanentIds);
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            case MultiPermanentChoiceContext.PutAttackingCreaturesOnLibrary ctx ->
                    putAttackingCreaturesOnLibrary(gameData, permanentIds, ctx);
            case MultiPermanentChoiceContext.ChooseCreaturesToAttackNextTurn ctx -> {
                restrictAttackersNextTurn(gameData, permanentIds, ctx);
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            default -> throw new IllegalStateException("Not a combat multi-permanent choice: " + context);
        };
    }

    private boolean allControlledBy(GameData gameData, UUID playerId, List<UUID> permanentIds) {
        return permanentIds.stream().allMatch(permanentId ->
                gameQueryService.findPermanentById(gameData, permanentId) != null
                        && playerId.equals(gameQueryService.findPermanentController(gameData, permanentId)));
    }

    private void returnToHand(GameData gameData, UUID playerId, List<UUID> permanentIds) {
        String playerName = gameData.playerIdToName.get(playerId);
        for (UUID permanentId : permanentIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            if (permanent == null) {
                continue;
            }
            permanentRemovalService.removePermanentToHand(gameData, permanent);
            gameLogService.append(gameData, GameLog.textCardText(playerName + " returns ", permanent.getCard(),
                    " to hand."));
        }
        permanentRemovalService.removeOrphanedAuras(gameData);
    }

    /**
     * Adds this owner's answer to the earlier ones and asks the next owner; once none is left, puts every chosen
     * creature on top of its owner's library and the rest on the bottom (several of one owner's on the bottom are
     * ordered by that owner afterwards).
     */
    private Epilogue putAttackingCreaturesOnLibrary(GameData gameData, List<UUID> topCreatureIds,
                                                    MultiPermanentChoiceContext.PutAttackingCreaturesOnLibrary context) {
        List<UUID> topIds = new ArrayList<>(context.topCreatureIds());
        topIds.addAll(topCreatureIds);
        Set<UUID> selectedTopIds = new HashSet<>(topCreatureIds);
        List<UUID> bottomIds = new ArrayList<>(context.bottomCreatureIds());
        for (UUID creatureId : context.ownerCreatureIds()) {
            if (!selectedTopIds.contains(creatureId)) {
                bottomIds.add(creatureId);
            }
        }
        if (putAttackingCreaturesOnLibraryHandler.beginNextChoice(gameData, context.sourceCardName(),
                context.remainingCreatureIds(), topIds, bottomIds)) {
            return Epilogue.NONE;
        }

        for (UUID creatureId : topIds.reversed()) {
            Permanent creature = gameQueryService.findPermanentById(gameData, creatureId);
            if (creature != null && permanentRemovalService.removePermanentToLibraryTop(gameData, creature)) {
                gameLogService.append(gameData,
                        GameLog.cardThen(creature.getCard(), " is put on top of its owner's library."));
            }
        }
        Map<UUID, List<Card>> bottomCardsByOwner = new LinkedHashMap<>();
        for (UUID creatureId : bottomIds) {
            Permanent creature = gameQueryService.findPermanentById(gameData, creatureId);
            UUID ownerId = creature == null ? null : putAttackingCreaturesOnLibraryHandler.ownerId(gameData, creature);
            if (creature != null && permanentRemovalService.removePermanentToLibraryBottom(gameData, creature)) {
                bottomCardsByOwner.computeIfAbsent(ownerId, ignored -> new ArrayList<>()).add(creature.getCard());
                gameLogService.append(gameData,
                        GameLog.cardThen(creature.getCard(), " is put on the bottom of its owner's library."));
            }
        }
        for (var ownerEntry : bottomCardsByOwner.entrySet()) {
            if (ownerEntry.getValue().size() < 2) continue;
            Set<UUID> cardIds = ownerEntry.getValue().stream().map(Card::getId).collect(Collectors.toSet());
            gameData.playerDecks.get(ownerEntry.getKey()).removeIf(card -> cardIds.contains(card.getId()));
            gameData.pendingLibraryBottomReorders.add(
                    new LibraryBottomReorderRequest(ownerEntry.getKey(), List.copyOf(ownerEntry.getValue())));
        }
        permanentRemovalService.removeOrphanedAuras(gameData);
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    private void restrictAttackersNextTurn(GameData gameData, List<UUID> permanentIds,
                                           MultiPermanentChoiceContext.ChooseCreaturesToAttackNextTurn context) {
        UUID targetPlayerId = context.targetPlayerId();
        gameData.restrictAttackersNextTurn(targetPlayerId, Set.copyOf(permanentIds),
                context.controllerId(), context.sourceCard());

        String playerName = gameData.playerIdToName.get(targetPlayerId);
        gameLogService.append(gameData, GameLog.text(playerName + " chooses " + permanentIds.size()
                + " creature(s) that must attack during their next turn; other creatures can't attack."));
    }
}
