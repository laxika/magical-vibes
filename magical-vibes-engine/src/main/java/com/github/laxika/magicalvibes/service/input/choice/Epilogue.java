package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.service.input.InputCompletionService;

/**
 * How an answered choice ends, named by its {@link ChoiceContinuation#apply} and run by
 * {@link InputCompletionService#end}. An answer that changed the game ends with {@link #FINISH}, whatever it changed:
 * that ending finds out from the game what is still to be done; one that added mana ends with {@link #MANA_ADDED}. The
 * others are for answers after which the game doesn't
 * go on at all, or not yet.
 */
public enum Epilogue {

    /** {@link InputCompletionService#finish}: the game goes on from where the answer left it. */
    FINISH,

    /**
     * {@link InputCompletionService#finishAddingMana}: {@link #FINISH} for an answer that put mana into a pool. The
     * player with priority afterwards isn't passed for automatically, so the mana can still be spent.
     */
    MANA_ADDED,

    /**
     * {@link InputCompletionService#publishStateAfterInput}: the answer opened the next prompt of the same choice, so
     * only the new state is recorded for the players' views.
     */
    NEXT_PROMPT,

    /**
     * {@link InputCompletionService#completeDeathReplayOrSba}: when a death replacement was chosen for an effect or a
     * choice answer stopped to ask about it (CR 616.1) and nothing more is asked first, completes that effect or
     * answer again; otherwise {@link #FINISH}. Only for answers to a death or destruction replacement question.
     */
    DEATH_REPLAY_OR_SBA,

    /**
     * {@link InputCompletionService#continueStartGameAfterChoice}: asks the next queued pregame "you may", then goes on
     * starting the game when nothing more is asked or awaited. Only for a choice made as the game begins, before the
     * first turn (a Legacy word, a Secret Mission, a pregame creature type), where no resolution is parked and no
     * priority is passed.
     */
    START_GAME,

    /**
     * Nothing: the continuation handed the answer to a pipeline that ends itself (a cast or activation made again
     * with the answer), began the next prompt and ended it there, or went on with the effect that asked
     * through {@link InputCompletionService#finishAskingEffect}.
     */
    NONE
}
