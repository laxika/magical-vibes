package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingBendOrBreak;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.BendOrBreakEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ContinueAfterDepartureEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ContinuesAfterDeparture;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class BendOrBreakEffectHandler implements NormalEffectHandlerBean, ContinuesAfterDeparture {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final GameOutcomeService gameOutcomeService;
    private final PlayerInputService playerInputService;
    private final DestructionSupport destructionSupport;
    private final TapUntapSupport tapUntapSupport;
    private final StepDepartureSupport stepDepartureSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return BendOrBreakEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        String sourceName = entry.getCard().getName();
        List<PendingBendOrBreak.PlayerPiles> playerPiles = new ArrayList<>();
        for (UUID playerId : apnapPlayers(gameData)) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) {
                continue;
            }
            List<UUID> landIds = battlefield.stream()
                    .filter(permanent -> !gameQueryService.isToken(gameData, permanent)
                            && gameQueryService.isLand(gameData, permanent))
                    .map(Permanent::getId)
                    .toList();
            if (!landIds.isEmpty()) {
                playerPiles.add(new PendingBendOrBreak.PlayerPiles(
                        playerId, landIds, List.of(), List.of(), null, null));
            }
        }

        if (playerPiles.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(sourceName + " resolves but no nontoken lands are separated."));
            return;
        }

        gameData.recordPileGroupingOrGuess(entry);
        gameData.queueInteraction(new PendingBendOrBreak(
                entry.getControllerId(), sourceName, playerPiles, 0));
        beginNextLandSeparation(gameData);
    }

    public void completeLandSeparation(GameData gameData, List<UUID> pile1Ids) {
        PendingBendOrBreak state = gameData.pollPendingInteraction(PendingBendOrBreak.class);
        PendingBendOrBreak.PlayerPiles current = currentPlayer(state);
        List<UUID> pile2Ids = current.landIds().stream()
                .filter(id -> !pile1Ids.contains(id))
                .toList();
        List<PendingBendOrBreak.PlayerPiles> updated = replaceCurrent(state,
                new PendingBendOrBreak.PlayerPiles(current.playerId(), current.landIds(),
                        pile1Ids, pile2Ids, null, null));

        int nextIndex = state.currentPlayerIndex() + 1;
        if (nextIndex >= updated.size()) {
            PendingBendOrBreak opponentChoiceState = new PendingBendOrBreak(
                    state.controllerId(), state.sourceName(), updated, 0);
            gameData.queueInteraction(opponentChoiceState);
            beginNextOpponentChoice(gameData);
        } else {
            gameData.queueInteraction(new PendingBendOrBreak(
                    state.controllerId(), state.sourceName(), updated, nextIndex));
            beginNextLandSeparation(gameData);
        }
    }

    public void completeOpponentChoice(GameData gameData, UUID opponentId) {
        PendingBendOrBreak state = gameData.pollPendingInteraction(PendingBendOrBreak.class);
        PendingBendOrBreak.PlayerPiles current = currentPlayer(state);
        List<PendingBendOrBreak.PlayerPiles> updated = replaceCurrent(state,
                new PendingBendOrBreak.PlayerPiles(current.playerId(), current.landIds(),
                        current.pile1Ids(), current.pile2Ids(), opponentId, null));
        PendingBendOrBreak updatedState = new PendingBendOrBreak(
                state.controllerId(), state.sourceName(), updated, state.currentPlayerIndex());
        gameData.queueInteraction(updatedState);
        beginPileChoice(gameData, updatedState);
    }

    public void completePileChoice(GameData gameData, boolean pile1Chosen) {
        PendingBendOrBreak state = gameData.pollPendingInteraction(PendingBendOrBreak.class);
        PendingBendOrBreak.PlayerPiles current = currentPlayer(state);
        List<PendingBendOrBreak.PlayerPiles> updated = replaceCurrent(state,
                new PendingBendOrBreak.PlayerPiles(current.playerId(), current.landIds(),
                        current.pile1Ids(), current.pile2Ids(), current.opponentId(), pile1Chosen));
        PendingBendOrBreak updatedState = new PendingBendOrBreak(
                state.controllerId(), state.sourceName(), updated, state.currentPlayerIndex() + 1);

        if (updatedState.currentPlayerIndex() >= updatedState.playerPiles().size()) {
            resolvePiles(gameData, updatedState);
            return;
        }

        gameData.queueInteraction(updatedState);
        beginNextOpponentChoice(gameData);
    }

    private void beginNextLandSeparation(GameData gameData) {
        PendingBendOrBreak state = gameData.peekPendingInteraction(PendingBendOrBreak.class);
        if (state.currentPlayerIndex() >= state.playerPiles().size()) {
            beginNextOpponentChoice(gameData);
            return;
        }

        PendingBendOrBreak.PlayerPiles current = currentPlayer(state);
        // Separating into piles chooses no permanent, so one that can't be chosen still goes into a pile.
        playerInputService.beginRuleMultiPermanentChoice(gameData, current.playerId(), current.landIds(),
                current.landIds().size(),
                new com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext.BendOrBreakLandSeparation(),
                "Separate your nontoken lands into two piles. "
                        + "Select lands for Pile 1 (unselected lands form Pile 2).");
    }

    private void beginNextOpponentChoice(GameData gameData) {
        PendingBendOrBreak state = gameData.peekPendingInteraction(PendingBendOrBreak.class);
        if (state.currentPlayerIndex() >= state.playerPiles().size()) {
            resolvePiles(gameData, state);
            return;
        }

        PendingBendOrBreak.PlayerPiles current = currentPlayer(state);
        List<UUID> opponentIds = gameData.orderedPlayerIds.stream()
                .filter(playerId -> !playerId.equals(current.playerId()))
                .toList();
        if (opponentIds.isEmpty()) {
            log.info("Game {} - {} has no opponent to choose a Bend or Break pile", gameData.id,
                    gameData.playerIdToName.get(current.playerId()));
            List<PendingBendOrBreak.PlayerPiles> updated = replaceCurrent(state,
                    new PendingBendOrBreak.PlayerPiles(current.playerId(), current.landIds(),
                            current.pile1Ids(), current.pile2Ids(), null, null));
            PendingBendOrBreak next = new PendingBendOrBreak(
                    state.controllerId(), state.sourceName(), updated, state.currentPlayerIndex() + 1);
            if (next.currentPlayerIndex() >= next.playerPiles().size()) {
                resolvePiles(gameData, next);
            } else {
                gameData.queueInteraction(next);
                beginNextOpponentChoice(gameData);
            }
            return;
        }

        if (opponentIds.size() == 1) {
            completeOpponentChoice(gameData, opponentIds.getFirst());
            return;
        }

        gameData.interaction.setPermanentChoiceContext(
                new PermanentChoiceContext.BendOrBreakOpponentChoice(current.playerId()));
        playerInputService.beginAnyTargetChoice(gameData, current.playerId(), List.of(), opponentIds,
                "Choose an opponent to choose a pile for "
                        + gameData.playerIdToName.get(current.playerId()) + "'s lands.");
    }

    private void beginPileChoice(GameData gameData, PendingBendOrBreak state) {
        PendingBendOrBreak.PlayerPiles current = currentPlayer(state);
        String playerName = gameData.playerIdToName.get(current.playerId());
        GameText prompt = GameText.builder().text("Choose a pile for " + playerName + "'s lands. Yes = Pile 1 (")
                .append(describePile(gameData, current.pile1Ids())).text("), No = Pile 2 (")
                .append(describePile(gameData, current.pile2Ids())).text(").").build();
        gameData.pendingMayAbilities.addFirst(new com.github.laxika.magicalvibes.model.PendingMayAbility(
                null, current.opponentId(), List.of(), prompt));
        playerInputService.processNextMayAbility(gameData);
    }

    /**
     * Destroys the lands of the chosen piles, then taps the lands of the other piles (CR 608.2c). The destruction is
     * the step the parked resolution resumes with, so every CR 616.1 question is asked before any land leaves and the
     * piles aren't chosen again; the lands to tap wait in the scratchpad's picks for the tap step that follows it.
     * With no parked resolution both happen at once.
     */
    private void resolvePiles(GameData gameData, PendingBendOrBreak state) {
        List<Permanent> toDestroy = new ArrayList<>();
        List<Permanent> toTap = new ArrayList<>();
        for (PendingBendOrBreak.PlayerPiles playerPiles : state.playerPiles()) {
            if (playerPiles.pile1Chosen() == null) {
                continue;
            }
            List<UUID> chosenIds = playerPiles.pile1Chosen() ? playerPiles.pile1Ids() : playerPiles.pile2Ids();
            List<UUID> otherIds = playerPiles.pile1Chosen() ? playerPiles.pile2Ids() : playerPiles.pile1Ids();
            addCurrentLands(gameData, chosenIds, toDestroy);
            addCurrentLands(gameData, otherIds, toTap);
        }

        if (toDestroy.isEmpty() && toTap.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(state.sourceName() + " resolves without affecting any lands."));
            return;
        }

        List<UUID> tapIds = toTap.stream().map(Permanent::getId).toList();
        StackEntry parked = gameData.pendingEffectResolutionEntry;
        if (parked != null && !toDestroy.isEmpty()) {
            parked.recordPicks(tapIds);
            stepDepartureSupport.departAfterChoice(gameData,
                    StepDepartureSupport.destructions(toDestroy.stream().map(Permanent::getId).toList(), false),
                    List.of(new ContinueAfterDepartureEffect(new BendOrBreakEffect())));
            return;
        }

        destructionSupport.destroyBatch(gameData, toDestroy, state.sourceName(), false);
        tapLands(gameData, tapIds, state.sourceName());
    }

    /** Taps the lands of the piles that weren't chosen, recorded as the scratchpad's picks. */
    @Override
    public void continueAfterDeparture(GameData gameData, StackEntry entry, CardEffect effect) {
        tapLands(gameData, entry.getResolutionResults().pickedIds(), entry.getCard().getName());
    }

    private void tapLands(GameData gameData, List<UUID> landIds, String sourceName) {
        for (UUID landId : landIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, landId);
            if (permanent == null) {
                continue;
            }
            tapUntapSupport.tapPermanent(gameData, permanent);
            gameLogService.append(gameData, GameLog.builder().ref(FaceDownVisibility.ref(gameData, permanent))
                    .text(" is tapped by " + sourceName + ".").build());
        }
        gameOutcomeService.checkWinCondition(gameData);
    }

    private void addCurrentLands(GameData gameData, List<UUID> ids, List<Permanent> destination) {
        for (UUID id : ids) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent != null && !gameQueryService.isToken(gameData, permanent)
                    && gameQueryService.isLand(gameData, permanent)) {
                destination.add(permanent);
            }
        }
    }

    private PendingBendOrBreak.PlayerPiles currentPlayer(PendingBendOrBreak state) {
        return state.playerPiles().get(state.currentPlayerIndex());
    }

    private List<PendingBendOrBreak.PlayerPiles> replaceCurrent(PendingBendOrBreak state,
                                                                  PendingBendOrBreak.PlayerPiles replacement) {
        List<PendingBendOrBreak.PlayerPiles> updated = new ArrayList<>(state.playerPiles());
        updated.set(state.currentPlayerIndex(), replacement);
        return updated;
    }

    /** The lands of a pile, each as a reference, so a face-down one is named only to a player who may look at it. */
    private GameText describePile(GameData gameData, List<UUID> ids) {
        List<GameText.ObjectRef> refs = ids.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(permanent -> permanent != null)
                .map(permanent -> FaceDownVisibility.ref(gameData, permanent))
                .toList();
        return GameText.join(refs, ", ", "empty");
    }

    private List<UUID> apnapPlayers(GameData gameData) {
        List<UUID> orderedPlayers = new ArrayList<>(gameData.orderedPlayerIds);
        int activeIndex = orderedPlayers.indexOf(gameData.activePlayerId);
        if (activeIndex <= 0) {
            return orderedPlayers;
        }
        List<UUID> rotated = new ArrayList<>(orderedPlayers.subList(activeIndex, orderedPlayers.size()));
        rotated.addAll(orderedPlayers.subList(0, activeIndex));
        return rotated;
    }
}
