package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Exile the permanents {@code subject} names as this resolves until the source permanent leaves the battlefield. When the source leaves (by any means), each exiled card
 * returns to the battlefield under its owner's control, tapped iff {@code returnTapped}.
 *
 * <p>The return linkage reuses {@link com.github.laxika.magicalvibes.model.GameData#exileReturnOnPermanentLeave},
 * which now holds one entry per exiled card. Used by Realm Razer (exile all lands, return tapped).
 *
 * @param subject      which permanents to exile: every one matching a filter ("exile all lands"), or those an earlier
 *                     step chose ("exile any number of other nontoken creatures you control",
 *                     {@code Subjects.thisWay(StepKind.CHOOSE)})
 * @param returnTapped whether the returned permanents enter tapped
 * @param requiresSourcePresent whether nothing is exiled once the source has left (CR 610.3b), as for every "until"
 *                     duration
 * @param returnsOnSourceLeavesTrigger whether the return is a separate leaves-the-battlefield triggered
 *                     ability (Realm Razer, Worldgorger Dragon style) that triggers even when the
 *                     enters ability never exiled anything, rather than a "until" duration
 */
public record ExileAllPermanentsUntilSourceLeavesEffect(PermanentSubject subject, boolean returnTapped,
                                                       boolean requiresSourcePresent,
                                                       boolean returnsOnSourceLeavesTrigger)
        implements CardEffect {

    /** Every permanent matching {@code filter}, whoever controls it. */
    public ExileAllPermanentsUntilSourceLeavesEffect(PermanentPredicate filter, boolean returnTapped,
                                                     boolean requiresSourcePresent,
                                                     boolean returnsOnSourceLeavesTrigger) {
        this(Subjects.controlledBy(Subjects.eachPlayer(), filter), returnTapped, requiresSourcePresent,
                returnsOnSourceLeavesTrigger);
    }

    /** "Exile [those chosen] until this leaves the battlefield": what the step before it chose. */
    public static ExileAllPermanentsUntilSourceLeavesEffect chosen() {
        return new ExileAllPermanentsUntilSourceLeavesEffect(Subjects.thisWay(StepKind.CHOOSE), false, true, false);
    }

    public ExileAllPermanentsUntilSourceLeavesEffect(PermanentPredicate filter, boolean returnTapped,
                                                     boolean requiresSourcePresent) {
        this(filter, returnTapped, requiresSourcePresent, false);
    }

}
