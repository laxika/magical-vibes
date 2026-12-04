package com.github.laxika.magicalvibes.model.action;

import com.github.laxika.magicalvibes.model.trigger.StepTrigger;

/**
 * The zone-change operation and timing point of a {@link DelayedPermanentAction}: each constant pairs the operation the
 * delayed triggered ability performs with the step that triggers it.
 */
public enum DelayedPermanentActionKind {

    EXILE_AT_END_STEP(Op.EXILE, StepTrigger.Moment.END_STEP),
    EXILE_WARPED_AT_END_STEP(Op.EXILE_WARPED, StepTrigger.Moment.END_STEP),
    SACRIFICE_AT_END_STEP(Op.SACRIFICE, StepTrigger.Moment.END_STEP),
    SACRIFICE_AT_NEXT_UPKEEP(Op.SACRIFICE, StepTrigger.Moment.UPKEEP),
    DESTROY_AT_END_STEP(Op.DESTROY, StepTrigger.Moment.END_STEP),
    RETURN_TO_HAND_AT_END_STEP(Op.RETURN_TO_HAND, StepTrigger.Moment.END_STEP),
    RETURN_TO_COMMAND_ZONE_AT_END_STEP(Op.RETURN_TO_COMMAND_ZONE, StepTrigger.Moment.END_STEP),
    EXILE_AT_END_OF_COMBAT(Op.EXILE, StepTrigger.Moment.END_OF_COMBAT),
    SACRIFICE_AT_END_OF_COMBAT(Op.SACRIFICE, StepTrigger.Moment.END_OF_COMBAT),
    DESTROY_AT_END_OF_COMBAT(Op.DESTROY, StepTrigger.Moment.END_OF_COMBAT),
    RETURN_TO_HAND_AT_END_OF_COMBAT(Op.RETURN_TO_HAND, StepTrigger.Moment.END_OF_COMBAT);

    /**
     * The zone-change operation the delayed triggered ability performs on the permanent. {@code EXILE_WARPED} is warp's
     * exile: the exiled card's owner may cast it after the current turn has ended for as long as it remains exiled
     * (CR 702.185a).
     */
    public enum Op { EXILE, EXILE_WARPED, SACRIFICE, DESTROY, RETURN_TO_HAND, RETURN_TO_COMMAND_ZONE }

    private final Op op;
    private final StepTrigger.Moment moment;

    DelayedPermanentActionKind(Op op, StepTrigger.Moment moment) {
        this.op = op;
        this.moment = moment;
    }

    public Op op() {
        return op;
    }

    /** The step or phase whose beginning triggers the delayed ability. */
    public StepTrigger.Moment moment() {
        return moment;
    }
}
