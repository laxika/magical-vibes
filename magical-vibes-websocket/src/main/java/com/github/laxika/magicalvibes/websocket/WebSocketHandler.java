package com.github.laxika.magicalvibes.websocket;

import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.Connection;
import com.github.laxika.magicalvibes.networking.MessageHandler;
import com.github.laxika.magicalvibes.networking.message.BottomCardsRequest;
import com.github.laxika.magicalvibes.networking.message.CreateGameRequest;
import com.github.laxika.magicalvibes.networking.message.DeclareAttackersRequest;
import com.github.laxika.magicalvibes.networking.message.DeclareBlockersRequest;
import com.github.laxika.magicalvibes.networking.message.ForetellRequest;
import com.github.laxika.magicalvibes.networking.message.JoinGameRequest;
import com.github.laxika.magicalvibes.networking.message.KeepHandRequest;
import com.github.laxika.magicalvibes.networking.message.LoginRequest;
import com.github.laxika.magicalvibes.networking.message.MulliganRequest;
import com.github.laxika.magicalvibes.networking.message.PassPriorityRequest;
import com.github.laxika.magicalvibes.networking.message.PlotRequest;
import com.github.laxika.magicalvibes.networking.message.RegisterRequest;
import com.github.laxika.magicalvibes.networking.message.ActivateAbilityRequest;
import com.github.laxika.magicalvibes.networking.message.ActivateExiledAbilityRequest;
import com.github.laxika.magicalvibes.networking.message.RevealSecretMissionRequest;
import com.github.laxika.magicalvibes.networking.message.ActivateGraveyardAbilityRequest;
import com.github.laxika.magicalvibes.networking.message.ActivateHandAbilityRequest;
import com.github.laxika.magicalvibes.networking.message.SetAutoStopsRequest;
import com.github.laxika.magicalvibes.networking.message.TapPermanentRequest;
import com.github.laxika.magicalvibes.networking.message.CombatDamageAssignedRequest;
import com.github.laxika.magicalvibes.networking.message.InteractionAnswerRequest;
import com.github.laxika.magicalvibes.networking.message.CreateDraftRequest;
import com.github.laxika.magicalvibes.networking.message.DraftPickRequest;
import com.github.laxika.magicalvibes.networking.message.RequestCardListRequest;
import com.github.laxika.magicalvibes.networking.message.SubmitDeckRequest;
import com.github.laxika.magicalvibes.networking.message.PaySearchTaxRequest;
import com.github.laxika.magicalvibes.networking.message.RevertManaActivationsRequest;
import com.github.laxika.magicalvibes.networking.message.SaveDeckRequest;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsRequest;
import com.github.laxika.magicalvibes.networking.model.MessageType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.*;

@Slf4j
@RequiredArgsConstructor
public class WebSocketHandler extends TextWebSocketHandler {

    private static final int TIMEOUT_SECONDS = 3;

    private final ObjectMapper objectMapper;
    private final MessageHandler messageHandler;
    private final WebSocketSessionManager sessionManager;
    private final ConcurrentHashMap<String, ScheduledFuture<?>> timeoutTasks = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(10);

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        log.info("WebSocket connection established: {}", session.getId());

        Connection connection = new WebSocketConnection(session, objectMapper);

        ScheduledFuture<?> timeoutTask = scheduler.schedule(() -> {
            try {
                if (connection.isOpen()) {
                    log.warn("Connection timeout for session: {}", session.getId());
                    messageHandler.handleTimeout(connection);
                }
            } finally {
                timeoutTasks.remove(session.getId());
            }
        }, TIMEOUT_SECONDS, TimeUnit.SECONDS);

        timeoutTasks.put(session.getId(), timeoutTask);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        log.debug("Received message from session {}: {}", session.getId(), message.getPayload());

        // Cancel timeout task on first message
        ScheduledFuture<?> timeoutTask = timeoutTasks.remove(session.getId());
        if (timeoutTask != null) {
            timeoutTask.cancel(false);
        }

        Connection connection = new WebSocketConnection(session, objectMapper);

        try {
            JsonNode jsonNode = objectMapper.readTree(message.getPayload());
            MessageType type = MessageType.valueOf(jsonNode.get("type").asString());

            JsonNode contextNode = jsonNode.get("gameContext");
            com.github.laxika.magicalvibes.model.GameContext context = contextNode == null || contextNode.isNull()
                    ? null : objectMapper.treeToValue(contextNode, com.github.laxika.magicalvibes.model.GameContext.class);
            if (jsonNode instanceof tools.jackson.databind.node.ObjectNode object) object.remove("gameContext");
            MessageHandler.GameRequest request = () -> {
            switch (type) {
                case LOGIN -> messageHandler.handleLogin(connection, objectMapper.treeToValue(jsonNode, LoginRequest.class));
                case REGISTER -> messageHandler.handleRegister(connection, objectMapper.treeToValue(jsonNode, RegisterRequest.class));
                case CREATE_GAME -> messageHandler.handleCreateGame(connection, objectMapper.treeToValue(jsonNode, CreateGameRequest.class));
                case JOIN_GAME -> messageHandler.handleJoinGame(connection, objectMapper.treeToValue(jsonNode, JoinGameRequest.class));
                case ACTIVATE_PLANAR_ABILITY -> messageHandler.handleActivatePlanarAbility(connection, objectMapper.treeToValue(jsonNode, com.github.laxika.magicalvibes.networking.message.ActivatePlanarAbilityRequest.class));
                case ROLL_PLANAR_DIE -> messageHandler.handleRollPlanarDie(connection, objectMapper.treeToValue(jsonNode, com.github.laxika.magicalvibes.networking.message.RollPlanarDieRequest.class));
                case PASS_PRIORITY -> messageHandler.handlePassPriority(connection, objectMapper.treeToValue(jsonNode, PassPriorityRequest.class));
                case KEEP_HAND -> messageHandler.handleKeepHand(connection, objectMapper.treeToValue(jsonNode, KeepHandRequest.class));
                case TAKE_MULLIGAN -> messageHandler.handleMulligan(connection, objectMapper.treeToValue(jsonNode, MulliganRequest.class));
                case BOTTOM_CARDS -> messageHandler.handleBottomCards(connection, objectMapper.treeToValue(jsonNode, BottomCardsRequest.class));
                case FORETELL -> messageHandler.handleForetell(connection, objectMapper.treeToValue(jsonNode, ForetellRequest.class));
                case PLOT -> messageHandler.handlePlot(connection, objectMapper.treeToValue(jsonNode, PlotRequest.class));
                case BEGIN_CAST -> messageHandler.handleBeginCast(connection, objectMapper.treeToValue(jsonNode, com.github.laxika.magicalvibes.networking.message.BeginCastRequest.class));
                case CANCEL_CAST -> messageHandler.handleCancelCast(connection, objectMapper.treeToValue(jsonNode, com.github.laxika.magicalvibes.networking.message.CancelCastRequest.class));
                case TAP_PERMANENT -> messageHandler.handleTapPermanent(connection, objectMapper.treeToValue(jsonNode, TapPermanentRequest.class));
                case ACTIVATE_ABILITY -> messageHandler.handleActivateAbility(connection, objectMapper.treeToValue(jsonNode, ActivateAbilityRequest.class));
                case ACTIVATE_EXILED_ABILITY -> messageHandler.handleActivateExiledAbility(connection, objectMapper.treeToValue(jsonNode, ActivateExiledAbilityRequest.class));
                case ACTIVATE_GRAVEYARD_ABILITY -> messageHandler.handleActivateGraveyardAbility(connection, objectMapper.treeToValue(jsonNode, ActivateGraveyardAbilityRequest.class));
                case REVEAL_SECRET_MISSION -> messageHandler.handleRevealSecretMission(connection, objectMapper.treeToValue(jsonNode, RevealSecretMissionRequest.class));
                case ACTIVATE_HAND_ABILITY -> messageHandler.handleActivateHandAbility(connection, objectMapper.treeToValue(jsonNode, ActivateHandAbilityRequest.class));
                case SET_AUTO_STOPS -> messageHandler.handleSetAutoStops(connection, objectMapper.treeToValue(jsonNode, SetAutoStopsRequest.class));
                case DECLARE_ATTACKERS -> messageHandler.handleDeclareAttackers(connection, objectMapper.treeToValue(jsonNode, DeclareAttackersRequest.class));
                case DECLARE_BLOCKERS -> messageHandler.handleDeclareBlockers(connection, objectMapper.treeToValue(jsonNode, DeclareBlockersRequest.class));
                case INTERACTION_ANSWER -> messageHandler.handleInteractionAnswer(connection, objectMapper.treeToValue(jsonNode, InteractionAnswerRequest.class));
                case CREATE_DRAFT -> messageHandler.handleCreateDraft(connection, objectMapper.treeToValue(jsonNode, CreateDraftRequest.class));
                case DRAFT_PICK -> messageHandler.handleDraftPick(connection, objectMapper.treeToValue(jsonNode, DraftPickRequest.class));
                case SUBMIT_DECK -> messageHandler.handleSubmitDeck(connection, objectMapper.treeToValue(jsonNode, SubmitDeckRequest.class));
                case COMBAT_DAMAGE_ASSIGNED -> messageHandler.handleCombatDamageAssigned(connection, objectMapper.treeToValue(jsonNode, CombatDamageAssignedRequest.class));
                case REQUEST_CARD_LIST -> messageHandler.handleRequestCardList(connection, objectMapper.treeToValue(jsonNode, RequestCardListRequest.class));
                case VALID_TARGETS_REQUEST -> messageHandler.handleValidTargetsRequest(connection, objectMapper.treeToValue(jsonNode, ValidTargetsRequest.class));
                case PAY_SEARCH_TAX -> messageHandler.handlePaySearchTax(connection, objectMapper.treeToValue(jsonNode, PaySearchTaxRequest.class));
                case PAY_DELAYED_TRIGGER_COST -> messageHandler.handlePayDelayedTriggerCost(connection, objectMapper.treeToValue(jsonNode, com.github.laxika.magicalvibes.networking.message.PayDelayedTriggerCostRequest.class));
                case REVERT_MANA_ACTIVATIONS -> messageHandler.handleRevertManaActivations(connection, objectMapper.treeToValue(jsonNode, RevertManaActivationsRequest.class));
                case LOAD_DECK -> messageHandler.handleLoadDeck(connection, objectMapper.treeToValue(jsonNode, com.github.laxika.magicalvibes.networking.message.LoadDeckRequest.class));
                case VALIDATE_DECK -> messageHandler.handleValidateDeck(connection, objectMapper.treeToValue(jsonNode, com.github.laxika.magicalvibes.networking.message.ValidateDeckRequest.class));
                case SAVE_DECK -> messageHandler.handleSaveDeck(connection, objectMapper.treeToValue(jsonNode, SaveDeckRequest.class));
                case SURRENDER -> messageHandler.handleSurrender(connection);
                case LEAVE_GAME -> messageHandler.handleLeaveGame(connection);
                case LEAVE_DRAFT -> messageHandler.handleLeaveDraft(connection);
                default -> messageHandler.handleError(connection, "Unknown message type: " + type);
            }
            };
            switch (type) {
                case LOGIN, REGISTER, CREATE_GAME, JOIN_GAME, CREATE_DRAFT, DRAFT_PICK, SUBMIT_DECK,
                     REQUEST_CARD_LIST, LOAD_DECK, VALIDATE_DECK, SAVE_DECK, LEAVE_DRAFT -> request.run();
                default -> messageHandler.dispatchGameRequest(connection, context, request);
            }
        } catch (Exception e) {
            log.error("Error processing message", e);
            try {
                messageHandler.handleError(connection, "Error processing request");
            } catch (Exception ex) {
                log.error("Error sending error message", ex);
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        log.info("WebSocket connection closed: {} with status: {}", session.getId(), status);
        notifyConnectionClosed(session);

        ScheduledFuture<?> task = timeoutTasks.remove(session.getId());
        if (task != null) {
            task.cancel(false);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.error("WebSocket transport error for session: {}", session.getId(), exception);
        notifyConnectionClosed(session);

        ScheduledFuture<?> task = timeoutTasks.remove(session.getId());
        if (task != null) {
            task.cancel(false);
        }
    }

    private void notifyConnectionClosed(WebSocketSession session) {
        Player player = sessionManager.getPlayer(session.getId());
        sessionManager.unregisterSession(session.getId());
        if (player != null) {
            try {
                messageHandler.handleConnectionClosed(player.getId());
            } catch (Exception e) {
                log.error("Error in connection-closed handler for player {}", player.getId(), e);
            }
        }
    }
}
