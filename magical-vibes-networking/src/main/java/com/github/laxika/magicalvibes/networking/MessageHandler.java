package com.github.laxika.magicalvibes.networking;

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
import com.github.laxika.magicalvibes.networking.message.SetAutoStopsRequest;
import com.github.laxika.magicalvibes.networking.message.ActivateAbilityRequest;
import com.github.laxika.magicalvibes.networking.message.ActivateExiledAbilityRequest;
import com.github.laxika.magicalvibes.networking.message.RevealSecretMissionRequest;
import com.github.laxika.magicalvibes.networking.message.ActivateGraveyardAbilityRequest;
import com.github.laxika.magicalvibes.networking.message.ActivateHandAbilityRequest;
import com.github.laxika.magicalvibes.networking.message.TapPermanentRequest;
import com.github.laxika.magicalvibes.networking.message.CombatDamageAssignedRequest;
import com.github.laxika.magicalvibes.networking.message.InteractionAnswerRequest;
import com.github.laxika.magicalvibes.networking.message.CreateDraftRequest;
import com.github.laxika.magicalvibes.networking.message.DraftPickRequest;
import com.github.laxika.magicalvibes.networking.message.RequestCardListRequest;
import com.github.laxika.magicalvibes.networking.message.SubmitDeckRequest;
import com.github.laxika.magicalvibes.networking.message.PaySearchTaxRequest;
import com.github.laxika.magicalvibes.networking.message.RevertManaActivationsRequest;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsRequest;
import com.github.laxika.magicalvibes.networking.message.SaveDeckRequest;

import java.util.UUID;

public interface MessageHandler {
    @FunctionalInterface
    interface GameRequest { void run() throws Exception; }

    default void dispatchGameRequest(Connection connection, com.github.laxika.magicalvibes.model.GameContext context,
                                     GameRequest request) throws Exception {
        request.run();
    }
    default void handleLoadDeck(com.github.laxika.magicalvibes.networking.Connection connection, com.github.laxika.magicalvibes.networking.message.LoadDeckRequest request) throws Exception {}
    default void handleValidateDeck(com.github.laxika.magicalvibes.networking.Connection connection, com.github.laxika.magicalvibes.networking.message.ValidateDeckRequest request) throws Exception {}


    void handleLogin(Connection connection, LoginRequest request) throws Exception;

    void handleRegister(Connection connection, RegisterRequest request) throws Exception;

    void handleCreateGame(Connection connection, CreateGameRequest request) throws Exception;

    void handleJoinGame(Connection connection, JoinGameRequest request) throws Exception;

    default void handleActivatePlanarAbility(Connection connection, com.github.laxika.magicalvibes.networking.message.ActivatePlanarAbilityRequest request) throws Exception {
        throw new UnsupportedOperationException("Planar abilities are not supported");
    }

    default void handleRollPlanarDie(Connection connection, com.github.laxika.magicalvibes.networking.message.RollPlanarDieRequest request) throws Exception {
        throw new UnsupportedOperationException("Planar rolling is not supported");
    }

    void handlePassPriority(Connection connection, PassPriorityRequest request) throws Exception;

    void handleKeepHand(Connection connection, KeepHandRequest request) throws Exception;

    void handleMulligan(Connection connection, MulliganRequest request) throws Exception;

    void handleBottomCards(Connection connection, BottomCardsRequest request) throws Exception;

    /** Foretells a card, a special action (CR 116.2h). */
    void handleForetell(Connection connection, ForetellRequest request) throws Exception;

    /** Plots a card, a special action (CR 116.2k). */
    void handlePlot(Connection connection, PlotRequest request) throws Exception;

    /** Begins a cast whose choices the engine asks for one at a time (CR 601.2b). */
    void handleBeginCast(Connection connection, com.github.laxika.magicalvibes.networking.message.BeginCastRequest request)
            throws Exception;

    /** Gives up the cast whose question the sender is being asked (CR 734.1). */
    void handleCancelCast(Connection connection, com.github.laxika.magicalvibes.networking.message.CancelCastRequest request)
            throws Exception;

    void handleTapPermanent(Connection connection, TapPermanentRequest request) throws Exception;

    void handleActivateAbility(Connection connection, ActivateAbilityRequest request) throws Exception;

    void handleActivateExiledAbility(Connection connection, ActivateExiledAbilityRequest request) throws Exception;

    void handleActivateGraveyardAbility(Connection connection, ActivateGraveyardAbilityRequest request) throws Exception;

    void handleRevealSecretMission(Connection connection, RevealSecretMissionRequest request) throws Exception;

    void handleActivateHandAbility(Connection connection, ActivateHandAbilityRequest request) throws Exception;

    void handleSetAutoStops(Connection connection, SetAutoStopsRequest request) throws Exception;

    void handleDeclareAttackers(Connection connection, DeclareAttackersRequest request) throws Exception;

    void handleDeclareBlockers(Connection connection, DeclareBlockersRequest request) throws Exception;

    void handleInteractionAnswer(Connection connection, InteractionAnswerRequest request) throws Exception;

    void handleCreateDraft(Connection connection, CreateDraftRequest request) throws Exception;

    void handleDraftPick(Connection connection, DraftPickRequest request) throws Exception;

    void handleSubmitDeck(Connection connection, SubmitDeckRequest request) throws Exception;

    void handleCombatDamageAssigned(Connection connection, CombatDamageAssignedRequest request) throws Exception;

    void handleRequestCardList(Connection connection, RequestCardListRequest request) throws Exception;

    void handleValidTargetsRequest(Connection connection, ValidTargetsRequest request) throws Exception;

    void handlePaySearchTax(Connection connection, PaySearchTaxRequest request) throws Exception;

    default void handlePayDelayedTriggerCost(Connection connection,
            com.github.laxika.magicalvibes.networking.message.PayDelayedTriggerCostRequest request) throws Exception {
        throw new UnsupportedOperationException("Delayed-trigger payments are not supported");
    }

    void handleRevertManaActivations(Connection connection, RevertManaActivationsRequest request) throws Exception;

    void handleSaveDeck(Connection connection, SaveDeckRequest request) throws Exception;

    void handleSurrender(Connection connection) throws Exception;

    void handleLeaveGame(Connection connection) throws Exception;

    void handleLeaveDraft(Connection connection) throws Exception;

    void handleTimeout(Connection connection);

    void handleError(Connection connection, String message) throws Exception;

    void handleConnectionClosed(UUID playerId);
}
