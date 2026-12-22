package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.service.input.InputCompletionService;

/**
 * How an answered choice ends, named by its {@link ChoiceContinuation#apply} and run by
 * {@link InputCompletionService#end}. Every kind but {@link #NONE} is one of the {@link InputCompletionService}
 * epilogues, the only code that resumes a resolution parked for the answer correctly; each returns early when the
 * continuation opened another prompt. Pick the kind the answer's branch ended with before it became a continuation:
 * the kinds differ in whether state-based actions run and whether priority passes are kept, and a few branches that
 * look alike still end differently.
 */
public enum Epilogue {

    /**
     * {@link InputCompletionService#processMayAbilitiesThenAutoPass}: asks the next queued "you may", resumes the
     * parked resolution, then clears priority passes and auto-passes. The default for an answer that changed nothing
     * state-based actions look at.
     */
    MAY_THEN_AUTO_PASS,

    /**
     * {@link InputCompletionService#processMayAbilitiesThenAutoPassPreservingPriority}: {@link #MAY_THEN_AUTO_PASS}
     * keeping the priority passes already made. For an answer given in the middle of a resolution.
     */
    MAY_THEN_AUTO_PASS_KEEPING_PASSES,

    /**
     * {@link InputCompletionService#sbaProcessMayAbilitiesThenAutoPass}: resumes a suspended prompt or a departure's
     * waiting damage, checks state-based actions when nothing is parked, then {@link #MAY_THEN_AUTO_PASS}. For an
     * answer that changed life totals, the battlefield or counters.
     */
    SBA_MAY_THEN_AUTO_PASS,

    /**
     * {@link InputCompletionService#sbaProcessMayAbilitiesThenAutoPassPreservingPriority}: the state-based prefix of
     * {@link #SBA_MAY_THEN_AUTO_PASS}, then {@link #MAY_THEN_AUTO_PASS_KEEPING_PASSES}. For a battlefield change made
     * in the middle of a resolution.
     */
    SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES,

    /**
     * {@link InputCompletionService#publishStateAfterInput}: only records the new state for the players' views. For an
     * answer that opened the next prompt of the same flow.
     */
    PUBLISH_STATE,

    /**
     * {@link InputCompletionService#sbaThenAutoPassWithoutResumingParkedResolution}: state-based actions and auto-pass
     * without resuming the parked resolution. Only for a mana ability's choice inside a "you may pay" flow, which
     * resumes that resolution itself.
     */
    WITHOUT_RESUMING_PARKED,

    /**
     * {@link InputCompletionService#completeDeathReplayOrSba}: when a death replacement was chosen for an effect or a
     * choice answer stopped to ask about it (CR 616.1) and nothing more is asked first, completes that effect or
     * answer again; otherwise {@link #SBA_MAY_THEN_AUTO_PASS}. Only for answers to a death or destruction replacement
     * question.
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
     * with the answer), began the next prompt and ended it there, or went on with the parked resolution at once
     * through {@link InputCompletionService#resumeParkedResolutionThen}, which ended it. Passed to that method, a
     * bare resume whose caller names its own ending.
     */
    NONE
}
