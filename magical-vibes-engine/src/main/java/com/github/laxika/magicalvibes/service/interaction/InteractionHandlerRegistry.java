package com.github.laxika.magicalvibes.service.interaction;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.event.GameEventAudience;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.service.ActingSeat;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Dispatches {@link PendingInteraction} kinds to their {@link InteractionHandler}s, keyed by
 * interaction record class. Created and populated by {@code GameEngineConfig} (same pattern
 * as {@code EffectHandlerRegistry}), so handler beans never create dependency cycles with
 * the services that dispatch through the registry.
 *
 */
public class InteractionHandlerRegistry {

    private final Map<Class<? extends PendingInteraction>, InteractionHandler<?>> handlers = new LinkedHashMap<>();
    private final Supplier<GameMutationCoordinator> mutationCoordinatorSupplier;

    public InteractionHandlerRegistry(Supplier<GameMutationCoordinator> mutationCoordinatorSupplier) {
        this.mutationCoordinatorSupplier =
                Objects.requireNonNull(mutationCoordinatorSupplier, "mutationCoordinatorSupplier");
    }

    public void register(InteractionHandler<?> handler) {
        handlers.put(handler.handledType(), handler);
    }

    public int size() {
        return handlers.size();
    }

    @SuppressWarnings("unchecked")
    private InteractionHandler<PendingInteraction> handlerFor(PendingInteraction interaction) {
        return (InteractionHandler<PendingInteraction>) handlers.get(interaction.getClass());
    }

    /**
     * Marks the interaction as active and prompts the deciding player (with mind-control
     * recipient redirection shared with {@code PlayerInputService} begin methods).
     */
    public void begin(GameData gameData, PendingInteraction interaction) {
        InteractionHandler<PendingInteraction> handler = handlerFor(interaction);
        if (handler == null) {
            throw new IllegalArgumentException("No interaction handler registered for " + interaction.getClass().getName());
        }
        gameData.interaction.beginInteraction(interaction);
        emitActiveDecision(gameData);
    }

    /**
     * Begins the interaction ahead of the active one, which waits suspended until it is answered
     * ({@link com.github.laxika.magicalvibes.model.InteractionState#beginInteractionAhead}), and prompts its deciding
     * player.
     */
    public void beginAhead(GameData gameData, PendingInteraction interaction) {
        InteractionHandler<PendingInteraction> handler = handlerFor(interaction);
        if (handler == null) {
            throw new IllegalArgumentException("No interaction handler registered for " + interaction.getClass().getName());
        }
        gameData.interaction.beginInteractionAhead(interaction);
        emitActiveDecision(gameData);
    }

    /**
     * Marks the interaction active without prompting, for begin sites that must interleave
     * other sends (e.g. a game-state broadcast) between the state change and the prompt.
     * Follow with {@link #promptActive}.
     */
    public void beginWithoutPrompt(GameData gameData, PendingInteraction interaction) {
        InteractionHandler<PendingInteraction> handler = handlerFor(interaction);
        if (handler == null) {
            throw new IllegalArgumentException("No interaction handler registered for " + interaction.getClass().getName());
        }
        gameData.interaction.beginInteraction(interaction);
    }

    /** Prompts the active interaction's deciding player (mind-control recipient resolved). */
    public void promptActive(GameData gameData) {
        PendingInteraction active = gameData.interaction.activeInteraction();
        if (active == null) {
            return;
        }
        InteractionHandler<PendingInteraction> handler = handlerFor(active);
        if (handler == null) {
            return;
        }
        emitActiveDecision(gameData);
    }

    /**
     * Re-delivers the currently active logical decision after an invalid answer without allocating
     * a new decision identity.
     */
    public void requestActiveDecision(GameData gameData) {
        PendingInteraction active = gameData.interaction.activeInteraction();
        if (active == null) {
            return;
        }
        InteractionHandler<PendingInteraction> handler = handlerFor(active);
        if (handler != null) {
            emitActiveDecision(gameData);
        }
    }

    /**
     * Once every prompt nested under a suspended interaction is answered, makes that interaction
     * active again and re-delivers it under its original decision identity. The input-completion epilogue calls
     * this before state-based actions, the parked resolution and auto-pass, and {@code GameService.handleInteractionAnswer} calls it for a handler that
     * ended without the epilogue, so the outer prompt is never stranded.
     *
     * @return {@code true} when an interaction was resumed
     */
    public boolean resumeSuspended(GameData gameData) {
        if (!gameData.interaction.resumeSuspendedInteraction()) {
            return false;
        }
        emitActiveDecision(gameData);
        return true;
    }

    private void emitActiveDecision(GameData gameData) {
        PendingInteraction active = gameData.interaction.activeInteraction();
        UUID decider = active.decidingPlayerId();
        UUID recipient = ActingSeat.decisionRecipient(gameData, decider);
        mutationCoordinatorSupplier.get().emit(gameData,
                new GameEventFact.DecisionRequested(
                        gameData.interaction.activeDecisionId(),
                        decider,
                        decisionKind(active)),
                GameEventAudience.player(recipient));
    }

    private static GameEventFact.DecisionKind decisionKind(PendingInteraction interaction) {
        if (interaction instanceof PendingInteraction.AttackerDeclaration) {
            return GameEventFact.DecisionKind.ATTACKER_DECLARATION;
        }
        if (interaction instanceof PendingInteraction.BlockerDeclaration) {
            return GameEventFact.DecisionKind.BLOCKER_DECLARATION;
        }
        if (interaction instanceof PendingInteraction.CombatDamageAssignment) {
            return GameEventFact.DecisionKind.COMBAT_DAMAGE_ASSIGNMENT;
        }
        return GameEventFact.DecisionKind.INTERACTION;
    }

    /**
     * Routes a wire answer to the active interaction's handler. Returns {@code false} when no
     * registered interaction is active or the answer shape does not match; the command boundary
     * then supplies the protocol error.
     *
     * <p>{@code player} is the acting seat, not necessarily the sender: a player who controls
     * another player makes that player's decisions as that player (CR 724.5) and still makes
     * their own (CR 724.8), and the caller has already mapped the sender to the seat that
     * decides. An answer from any seat other than the interaction's
     * {@link PendingInteraction#decidingPlayerId() deciding player} is refused here, before any
     * handler runs, so the interaction stays awaited.
     *
     * @throws IllegalStateException {@code "Not your turn to choose"} when {@code player} is not
     *                               the deciding player
     */
    public boolean dispatchAnswer(GameData gameData, Player player, InteractionAnswer answer) {
        PendingInteraction active = gameData.interaction.activeInteraction();
        if (active == null) {
            return false;
        }
        InteractionHandler<PendingInteraction> handler = handlerFor(active);
        if (handler == null || !handler.acceptsAnswer(active, answer)) {
            return false;
        }
        if (!player.getId().equals(active.decidingPlayerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }
        handler.handleAnswer(gameData, player, active, answer);
        return true;
    }

    /** Exact interaction classes registered for answer handling. */
    public java.util.Set<Class<? extends PendingInteraction>> registeredTypes() {
        return java.util.Set.copyOf(handlers.keySet());
    }
}
