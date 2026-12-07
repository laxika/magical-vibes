package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;

/**
 * Gives the resolving spell or ability's controller a boon: a delayed triggered ability (CR 603.7a) with no stated
 * duration that triggers {@code uses} times ("you get a two-time boon with 'whenever you sacrifice one or more
 * permanents, seek a nonland card'", Tasteful Offering), its source the maker's (CR 603.7d, 603.7e).
 *
 * <p>It is used up as it triggers, so one whose intervening "if" doesn't hold waits: "you get a one-time boon with 'at
 * the beginning of your end step, if ..., ...'" (Underbridge Warlock) triggers at the first such step whose "if" holds.
 *
 * @param uses         how many times it triggers before it ends
 * @param ability      the boon's ability
 * @param targetFilter what its targets, chosen as it goes on the stack (CR 603.3d), must match; {@code null} = the
 *                     effects' own
 */
public record CreateBoonEffect(int uses, TriggeredAbility ability, TargetFilter targetFilter) implements CardEffect {

    public CreateBoonEffect {
        if (uses <= 0) {
            throw new IllegalArgumentException("A boon must have at least one use");
        }
        if (ability == null) {
            throw new IllegalArgumentException("A boon has an ability");
        }
    }

    /** A {@code uses}-time boon with {@code ability}. */
    public CreateBoonEffect(int uses, TriggeredAbility ability) {
        this(uses, ability, null);
    }
}
