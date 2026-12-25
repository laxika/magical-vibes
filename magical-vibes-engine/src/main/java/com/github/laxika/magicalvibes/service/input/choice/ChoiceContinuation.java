package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;

import java.util.Set;

/**
 * What an answer to a list, permanent, multi-permanent, yes/no, card or card order choice does, for the context records
 * named by {@link #contextTypes()}. {@link ChoiceContinuationRegistry} owns the bookkeeping every answer shares: it checks the
 * answering player is the deciding player and the answer has the shape the prompt allows, runs {@link #validate},
 * clears the awaited input, calls {@link #apply} and ends with the {@link Epilogue} that returns. A continuation holds
 * only the game logic of its answer, injects only what that logic uses and never calls {@code mutate} or synchronizes
 * on the game: it runs inside the answer's mutation.
 *
 * <p>Implement one of {@link ListChoiceContinuation}, {@link PermanentChoiceContinuation},
 * {@link MultiPermanentChoiceContinuation}, {@link YesNoChoiceContinuation}, {@link CardChoiceContinuation} or
 * {@link CardOrderContinuation}, as a Spring bean; {@code GameEngineConfig} registers every one.
 *
 * @param <C> the context record type (or a common supertype when one continuation serves several near copies)
 * @param <A> the answer: a {@link ListAnswer}, a chosen id, the chosen ids, whether it was accepted, the
 *            chosen cards, or the ordered cards
 */
public interface ChoiceContinuation<C, A> {

    /** The context records this continuation answers, each by its exact class. */
    Set<Class<? extends C>> contextTypes();

    /**
     * Refuses an answer the game state makes illegal beyond what the prompt and the record declare (a chosen permanent
     * that has become tapped), by throwing. Runs before the awaited input is cleared, so a refused answer leaves the
     * same prompt waiting; it must change nothing.
     */
    default void validate(GameData gameData, Player player, C context, A answer) {
    }

    /**
     * Whether applying {@code answer} sacrifices, destroys or otherwise kills before it changes anything else. Such an
     * apply runs with a creature's competing death replacements asked about first (CR 616.1): it may stop at the first
     * kill and is then applied again, with the same answer, once they are chosen.
     */
    default boolean killsBeforeChangingAnything(C context, A answer) {
        return false;
    }

    /**
     * Carries out the answer; the awaited input is already cleared. Returns how the answer ends.
     *
     * @param player the deciding player who answered (the controlled player's seat when a controller answers for
     *               them)
     */
    Epilogue apply(GameData gameData, Player player, C context, A answer);
}
