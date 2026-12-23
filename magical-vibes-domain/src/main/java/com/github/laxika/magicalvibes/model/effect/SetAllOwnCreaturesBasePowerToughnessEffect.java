package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Sets the base power and toughness of a set of permanents the controller controls to the given
 * values until end of turn (CR 613, layer 7b: counters and other modifiers still apply on top).
 * The amounts are {@link DynamicAmount}s so "base power and toughness X/X" (where X is a paid
 * cost, e.g. Mirror Entity) and a fixed value are the same effect. The amount is evaluated once
 * on resolution and applied uniformly to the whole set, which is found once, too (CR 611.2c).
 *
 * <p>The constructors name the creatures you control. {@link #permanentsYouControl} is for a wording that names a
 * creature type without "creature" ("Wraiths you control"): it covers noncreature permanents of the type as well,
 * and theirs applies once they become creatures (CR 109.2, 208.3a).
 *
 * @param subject the permanents affected, a set the effect's controller controls
 * @param filter  narrows the set, judged with the source as context, or {@code null}
 */
public record SetAllOwnCreaturesBasePowerToughnessEffect(
        DynamicAmount power,
        DynamicAmount toughness,
        PermanentSubject subject,
        PermanentPredicate filter
) implements CardEffect {

    public SetAllOwnCreaturesBasePowerToughnessEffect(DynamicAmount power, DynamicAmount toughness) {
        this(power, toughness, null);
    }

    public SetAllOwnCreaturesBasePowerToughnessEffect(DynamicAmount power, DynamicAmount toughness,
                                                      PermanentPredicate filter) {
        this(power, toughness, Subjects.creaturesYouControl(), filter);
    }

    /** Convenience for a plain fixed base P/T. */
    public SetAllOwnCreaturesBasePowerToughnessEffect(int power, int toughness) {
        this(power, toughness, null);
    }

    /** Convenience for a plain fixed base P/T restricted by a filter. */
    public SetAllOwnCreaturesBasePowerToughnessEffect(int power, int toughness, PermanentPredicate filter) {
        this(new Fixed(power), new Fixed(toughness), filter);
    }

    /** "[Wraiths] you control have base power and toughness p/t until end of turn", noncreature ones included. */
    public static SetAllOwnCreaturesBasePowerToughnessEffect permanentsYouControl(
            int power, int toughness, PermanentPredicate filter) {
        return permanentsYouControl(new Fixed(power), new Fixed(toughness), filter);
    }

    /** {@link #permanentsYouControl(int, int, PermanentPredicate)} with X found once as the effect resolves. */
    public static SetAllOwnCreaturesBasePowerToughnessEffect permanentsYouControl(
            DynamicAmount power, DynamicAmount toughness, PermanentPredicate filter) {
        return new SetAllOwnCreaturesBasePowerToughnessEffect(
                power, toughness, Subjects.permanentsYouControl(), filter);
    }
}
