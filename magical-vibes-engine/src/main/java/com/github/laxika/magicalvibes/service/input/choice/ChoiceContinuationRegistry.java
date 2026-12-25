package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardOrderContext;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SelectionCount;
import com.github.laxika.magicalvibes.model.VoteChoiceContext;
import com.github.laxika.magicalvibes.model.YesNoContext;
import com.github.laxika.magicalvibes.service.effect.normalfx.VotingSupport;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceHandlerService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceTriggerHandlerService;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The one path an answer to a list, permanent, multi-permanent, yes/no, card or card order choice takes when its
 * context record has a {@link ChoiceContinuation}, keyed by the record's exact class (as {@code InteractionHandlerRegistry} and
 * {@code EffectHandlerRegistry} key theirs). Created and filled by {@code GameEngineConfig}. Completing an answer:
 * <ol>
 *   <li><b>validate</b>, changing nothing: the answering player is the deciding player; the answer has the prompt's
 *       shape (a listed key, a key that isn't an illegal greyed-out option, an offered id, distinct offered ids as many
 *       as the context's {@link SelectionCount} allows); then {@link ChoiceContinuation#validate};</li>
 *   <li><b>hold a vote</b>: a vote answer ({@link VoteChoiceContext}) from a voter who may vote an additional time is
 *       held while they are asked whether to (CR 701.38d, {@link VotingSupport#offerAdditionalVote}); the answer
 *       is given again once they answer, and goes no further now;</li>
 *   <li><b>clear</b> the awaited input;</li>
 *   <li><b>apply</b>, with a creature's competing death replacements asked about first (CR 616.1) when the
 *       continuation {@link ChoiceContinuation#killsBeforeChangingAnything kills before it changes anything}; a stopped
 *       apply is stored as a {@link GameData.ContinuationReplay} and {@link #reapply applied again} later;</li>
 *   <li><b>end</b> with the {@link Epilogue} apply returned ({@link InputCompletionService#end}).</li>
 * </ol>
 * A refused answer throws before the clear, so the same prompt, under the same decision id, stays awaited.
 *
 * <p>Every context of these choices has a continuation, so {@code YesNoPickInteractionHandler},
 * {@code HandCardPickInteractionHandler}, {@code CardPickInteractionHandler},
 * {@code ChoiceHandlerService.handleListChoice}, {@code PermanentChoiceHandlerService.handlePermanentChosen} and
 * {@code MultiPermanentChoiceHandlerService.handleMultiplePermanentsChosen} hand every answer here, and
 * {@code LibraryReorderInteractionHandler} the answer to every order with a context.
 */
public class ChoiceContinuationRegistry {

    private final Map<Class<?>, ListChoiceContinuation<?>> listContinuations = new HashMap<>();
    private final Map<Class<?>, PermanentChoiceContinuation<?>> permanentContinuations = new HashMap<>();
    private final Map<Class<?>, MultiPermanentChoiceContinuation<?>> multiPermanentContinuations = new HashMap<>();

    private final Map<Class<?>, YesNoChoiceContinuation<?>> yesNoContinuations = new HashMap<>();
    private final Map<Class<?>, CardChoiceContinuation<?>> cardChoiceContinuations = new HashMap<>();
    private final Map<Class<?>, CardOrderContinuation<?>> cardOrderContinuations = new HashMap<>();

    private final Supplier<InputCompletionService> inputCompletionService;
    private final Supplier<PermanentChoiceHandlerService> permanentChoiceHandlerService;
    private final Supplier<PermanentChoiceTriggerHandlerService> permanentChoiceTriggerHandlerService;
    private final Supplier<VotingSupport> votingSupport;

    /**
     * The services are looked up when an answer is completed, not when the registry is made, so the registry, which the
     * answer entry points inject, never takes part in a dependency cycle.
     */
    public ChoiceContinuationRegistry(Supplier<InputCompletionService> inputCompletionService,
                                      Supplier<PermanentChoiceHandlerService> permanentChoiceHandlerService,
                                      Supplier<PermanentChoiceTriggerHandlerService>
                                              permanentChoiceTriggerHandlerService,
                                      Supplier<VotingSupport> votingSupport) {
        this.inputCompletionService = Objects.requireNonNull(inputCompletionService);
        this.permanentChoiceHandlerService = Objects.requireNonNull(permanentChoiceHandlerService);
        this.permanentChoiceTriggerHandlerService = Objects.requireNonNull(permanentChoiceTriggerHandlerService);
        this.votingSupport = Objects.requireNonNull(votingSupport);
    }

    /**
     * Registers {@code continuation} for each of its context types.
     *
     * @throws IllegalStateException when a context type already has a continuation, or the continuation is none of
     *                               the carrier kinds
     */
    public void register(ChoiceContinuation<?, ?> continuation) {
        Map<Class<?>, Object> target = switch (continuation) {
            case ListChoiceContinuation<?> ignored -> cast(listContinuations);
            case PermanentChoiceContinuation<?> ignored -> cast(permanentContinuations);
            case MultiPermanentChoiceContinuation<?> ignored -> cast(multiPermanentContinuations);
            case YesNoChoiceContinuation<?> ignored -> cast(yesNoContinuations);
            case CardChoiceContinuation<?> ignored -> cast(cardChoiceContinuations);
            case CardOrderContinuation<?> ignored -> cast(cardOrderContinuations);
            default -> throw new IllegalStateException("Not a continuation of any carrier: "
                    + continuation.getClass().getName());
        };
        for (Class<?> type : continuation.contextTypes()) {
            Object existing = target.putIfAbsent(type, continuation);
            if (existing != null) {
                throw new IllegalStateException("Two continuations for " + type.getName() + ": "
                        + existing.getClass().getName() + " and " + continuation.getClass().getName());
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Map<Class<?>, Object> cast(Map continuations) {
        return continuations;
    }

    /** The number of context types with a continuation. */
    public int size() {
        return listContinuations.size() + permanentContinuations.size() + multiPermanentContinuations.size()
                + yesNoContinuations.size() + cardChoiceContinuations.size() + cardOrderContinuations.size();
    }

    /** Completes {@code key} as {@code player}'s answer to the list choice {@code choice}. */
    public void completeList(GameData gameData, Player player, PendingInteraction.ColorChoice choice, String key) {
        requireDecider(player, choice);
        requireListedKey(choice, key);
        complete(gameData, player, choice, listContinuation(choice.context()), choice.context(),
                ListAnswer.of(choice, key));
    }

    /** Completes {@code chosenId} as {@code player}'s answer to the permanent choice {@code choice}. */
    public void completePermanent(GameData gameData, Player player, PendingInteraction.PermanentChoice choice,
                                  UUID chosenId) {
        requireDecider(player, choice);
        if (!choice.validIds().contains(chosenId)) {
            throw new IllegalStateException(permanentChoiceTriggerHandlerService.get()
                    .rejectedChoiceMessage(gameData, choice.context(), chosenId));
        }
        complete(gameData, player, choice, permanentContinuation(choice.context()), choice.context(), chosenId);
    }

    /**
     * Completes {@code player} choosing nothing as the answer to the permanent choice {@code choice}, which its
     * continuation is given as a {@code null} id: a champion ability's controller declining to exile a creature. The
     * caller checks that the choice may be declined.
     */
    public void completePermanentDeclined(GameData gameData, Player player, PendingInteraction.PermanentChoice choice) {
        requireDecider(player, choice);
        complete(gameData, player, choice, permanentContinuation(choice.context()), choice.context(), null);
    }

    /** Completes {@code chosenIds} as {@code player}'s answer to the multi-permanent choice {@code choice}. */
    public void completeMultiPermanent(GameData gameData, Player player,
                                       PendingInteraction.MultiPermanentChoice choice, List<UUID> chosenIds) {
        List<UUID> ids = chosenIds == null ? List.of() : List.copyOf(chosenIds);
        requireDecider(player, choice);
        requireMultiPermanentShape(choice, ids);
        complete(gameData, player, choice, multiPermanentContinuation(choice.context()), choice.context(), ids);
    }

    /**
     * Completes {@code accepted} as {@code player}'s answer to the yes/no question {@code choice}.
     *
     * @throws IllegalStateException also when it accepts a payment the prompt says can't be made
     */
    public void completeYesNo(GameData gameData, Player player, PendingInteraction.YesNoPick choice,
                              boolean accepted) {
        requireDecider(player, choice);
        if (accepted && !choice.canPay()) {
            throw new IllegalStateException("Cannot pay");
        }
        complete(gameData, player, choice, yesNoContinuation(choice.context()), choice.context(), accepted);
    }

    /**
     * Completes the card at {@code cardIndex} of the hand {@code choice} is made from as {@code player}'s answer to it.
     * Index -1 declines a choice that may be declined, which its continuation is given as no card.
     */
    public void completeHandCard(GameData gameData, Player player, PendingInteraction.HandCardPick choice,
                                 int cardIndex) {
        requireDecider(player, choice);
        List<Card> chosen = List.of();
        if (cardIndex != -1 || !choice.canDecline()) {
            List<Card> hand = gameData.playerHands.getOrDefault(choice.handOwnerId(), List.of());
            if (!choice.validIndices().contains(cardIndex) || cardIndex >= hand.size()) {
                throw new IllegalStateException("Invalid card index: " + cardIndex);
            }
            chosen = List.of(hand.get(cardIndex));
        }
        complete(gameData, player, choice, cardChoiceContinuation(choice.context()), choice.context(), chosen);
    }

    /** Completes the cards {@code chosenIds} name as {@code player}'s answer to the card choice {@code choice}. */
    public void completeCards(GameData gameData, Player player, PendingInteraction.CardPick choice,
                              List<UUID> chosenIds) {
        requireDecider(player, choice);
        List<UUID> ids = chosenIds == null ? List.of() : List.copyOf(chosenIds);
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new IllegalStateException("Duplicate card IDs in selection");
        }
        if (!choice.count().allows(ids.size())) {
            throw new IllegalStateException(choice.count().refusal(ids.size(), "card"));
        }
        List<Card> chosen = ids.stream()
                .map(id -> choice.cards().stream().filter(card -> card.getId().equals(id)).findFirst()
                        .orElseThrow(() -> new IllegalStateException("Invalid selection: " + id)))
                .toList();
        complete(gameData, player, choice, cardChoiceContinuation(choice.context()), choice.context(), chosen);
    }

    /**
     * Completes {@code ordered}, the cards of {@code choice} in the order {@code player} chose, as the answer to an
     * order with a context. The caller checks that they are those cards, each once.
     */
    public void completeCardOrder(GameData gameData, Player player, PendingInteraction.LibraryReorder choice,
                                  List<Card> ordered) {
        requireDecider(player, choice);
        complete(gameData, player, choice, cardOrderContinuation(choice.context()), choice.context(), ordered);
    }

    /**
     * Applies a stored answer again once the death replacements its first apply asked about are chosen (CR 616.1),
     * and ends it. Nothing is checked or cleared again: the answer was checked and the prompt cleared the first time.
     * Also applies an answer no prompt was opened for, the only candidate there was to choose (a lone permanent to
     * sacrifice), as if it had been chosen.
     */
    public void reapply(GameData gameData, GameData.ContinuationReplay replay) {
        switch (replay.carrier()) {
            case PendingInteraction.ColorChoice choice -> applyAndEnd(gameData, replay.player(), choice,
                    listContinuation(choice.context()), choice.context(), (ListAnswer) replay.answer());
            case PendingInteraction.PermanentChoice choice -> applyAndEnd(gameData, replay.player(), choice,
                    permanentContinuation(choice.context()), choice.context(), (UUID) replay.answer());
            case PendingInteraction.MultiPermanentChoice choice -> applyAndEnd(gameData, replay.player(), choice,
                    multiPermanentContinuation(choice.context()), choice.context(), castIds(replay.answer()));
            case PendingInteraction.YesNoPick choice -> applyAndEnd(gameData, replay.player(), choice,
                    yesNoContinuation(choice.context()), choice.context(), (Boolean) replay.answer());
            case PendingInteraction.HandCardPick choice -> applyAndEnd(gameData, replay.player(), choice,
                    cardChoiceContinuation(choice.context()), choice.context(), castCards(replay.answer()));
            case PendingInteraction.CardPick choice -> applyAndEnd(gameData, replay.player(), choice,
                    cardChoiceContinuation(choice.context()), choice.context(), castCards(replay.answer()));
            case PendingInteraction.LibraryReorder choice -> applyAndEnd(gameData, replay.player(), choice,
                    cardOrderContinuation(choice.context()), choice.context(), castCards(replay.answer()));
            default -> throw new IllegalStateException("Not a choice continuation's carrier: " + replay.carrier());
        }
    }

    @SuppressWarnings("unchecked")
    private static List<UUID> castIds(Object answer) {
        return (List<UUID>) answer;
    }

    @SuppressWarnings("unchecked")
    private static List<Card> castCards(Object answer) {
        return (List<Card>) answer;
    }

    /**
     * Refuses an answer from anyone but {@code interaction}'s deciding player. {@code player} is the acting seat: a
     * player controlling another player answers that player's choices as that player (CR 724.5).
     *
     * @throws IllegalStateException {@code "Not your turn to choose"}
     */
    public static void requireDecider(Player player, PendingInteraction interaction) {
        if (interaction == null || !player.getId().equals(interaction.decidingPlayerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }
    }

    /**
     * Refuses a list answer the prompt doesn't allow: a key it didn't list, unless its context
     * {@link ChoiceContext#acceptsUnlistedKey() takes a typed card name} (CR 201.4), or a greyed-out key its context
     * {@link ChoiceContext#disabledOptionsAreIllegal() makes illegal}.
     *
     * @throws IllegalArgumentException {@code "Invalid choice: <key>"} or {@code "Option cannot be chosen: <key>"}
     */
    public static void requireListedKey(PendingInteraction.ColorChoice choice, String key) {
        ChoiceContext context = choice.context();
        if ((context == null || !context.acceptsUnlistedKey()) && !choice.keys().contains(key)) {
            throw new IllegalArgumentException("Invalid choice: " + key);
        }
        if (context != null && context.disabledOptionsAreIllegal() && choice.disabledOptions().contains(key)) {
            throw new IllegalArgumentException("Option cannot be chosen: " + key);
        }
    }

    /**
     * Refuses a multi-permanent answer the prompt doesn't allow: more than its maximum, the same id twice, an id it
     * didn't offer, or a number of ids its context's {@link SelectionCount} doesn't allow.
     *
     * @throws IllegalStateException naming what was wrong
     */
    public static void requireMultiPermanentShape(PendingInteraction.MultiPermanentChoice choice, List<UUID> ids) {
        if (ids.size() > choice.maxCount()) {
            throw new IllegalStateException("Too many permanents selected: " + ids.size() + " > " + choice.maxCount());
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new IllegalStateException("Duplicate permanent IDs in selection");
        }
        Set<UUID> offered = new HashSet<>(choice.validIds());
        offered.addAll(choice.validPlayerIds());
        offered.addAll(choice.validCardIds());
        for (UUID id : ids) {
            if (!offered.contains(id)) {
                throw new IllegalStateException("Invalid selection: " + id);
            }
        }
        if (choice.context() != null) {
            SelectionCount count = choice.context().selectionCount(choice.maxCount());
            if (!count.allows(ids.size())) {
                throw new IllegalStateException(count.refusal(ids.size()));
            }
        }
    }

    private <C, A> void complete(GameData gameData, Player player, PendingInteraction carrier,
                                 ChoiceContinuation<C, A> continuation, C context, A answer) {
        continuation.validate(gameData, player, context, answer);
        if (context instanceof VoteChoiceContext && heldForAdditionalVote(gameData, player, carrier, answer)) {
            return;
        }
        gameData.interaction.clearAwaitingInput();
        applyAndEnd(gameData, player, carrier, continuation, context, answer);
    }

    /**
     * Whether the vote {@code answer} was held because its voter may vote an additional time and is now asked whether
     * to; the offer replaced the vote prompt.
     */
    private boolean heldForAdditionalVote(GameData gameData, Player player, PendingInteraction carrier,
                                          Object answer) {
        return switch (answer) {
            case ListAnswer list -> votingSupport.get().offerAdditionalVote(gameData, player.getId(), carrier,
                    list.key(), List.of());
            case List<?> ids -> votingSupport.get().offerAdditionalVote(gameData, player.getId(), carrier, null,
                    castIds(ids));
            default -> false;
        };
    }

    private <C, A> void applyAndEnd(GameData gameData, Player player, PendingInteraction carrier,
                                    ChoiceContinuation<C, A> continuation, C context, A answer) {
        Epilogue[] ending = new Epilogue[1];
        if (continuation.killsBeforeChangingAnything(context, answer)) {
            boolean stopped = permanentChoiceHandlerService.get().runAskingDeathReplacementsFirst(gameData,
                    () -> ending[0] = continuation.apply(gameData, player, context, answer),
                    new GameData.ContinuationReplay(player, carrier, answer));
            if (stopped) {
                return;
            }
        } else {
            ending[0] = continuation.apply(gameData, player, context, answer);
        }
        inputCompletionService.get().end(gameData, Objects.requireNonNull(ending[0],
                () -> continuation.getClass().getName() + " returned no epilogue"));
    }

    @SuppressWarnings("unchecked")
    private ChoiceContinuation<ChoiceContext, ListAnswer> listContinuation(ChoiceContext context) {
        return (ChoiceContinuation<ChoiceContext, ListAnswer>) required(listContinuations, context);
    }

    @SuppressWarnings("unchecked")
    private ChoiceContinuation<PermanentChoiceContext, UUID> permanentContinuation(PermanentChoiceContext context) {
        return (ChoiceContinuation<PermanentChoiceContext, UUID>) required(permanentContinuations, context);
    }

    @SuppressWarnings("unchecked")
    private ChoiceContinuation<MultiPermanentChoiceContext, List<UUID>> multiPermanentContinuation(
            MultiPermanentChoiceContext context) {
        return (ChoiceContinuation<MultiPermanentChoiceContext, List<UUID>>)
                required(multiPermanentContinuations, context);
    }

    @SuppressWarnings("unchecked")
    private ChoiceContinuation<YesNoContext, Boolean> yesNoContinuation(YesNoContext context) {
        return (ChoiceContinuation<YesNoContext, Boolean>) required(yesNoContinuations, context);
    }

    @SuppressWarnings("unchecked")
    private ChoiceContinuation<CardChoiceContext, List<Card>> cardChoiceContinuation(CardChoiceContext context) {
        return (ChoiceContinuation<CardChoiceContext, List<Card>>) required(cardChoiceContinuations, context);
    }

    @SuppressWarnings("unchecked")
    private ChoiceContinuation<CardOrderContext, List<Card>> cardOrderContinuation(CardOrderContext context) {
        return (ChoiceContinuation<CardOrderContext, List<Card>>) required(cardOrderContinuations, context);
    }

    private static Object required(Map<Class<?>, ?> continuations, Object context) {
        Object continuation = context == null ? null : continuations.get(context.getClass());
        if (continuation == null) {
            throw new IllegalStateException("No choice continuation for " + context);
        }
        return continuation;
    }
}
