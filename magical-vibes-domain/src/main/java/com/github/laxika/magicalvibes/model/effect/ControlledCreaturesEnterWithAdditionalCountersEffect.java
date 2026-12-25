package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

/**
 * Static ability that functions while the source permanent is on the battlefield:
 * each other creature with the specified {@code subtype} controlled by the source's
 * controller enters the battlefield with additional +1/+1 counters. The amount may be
 * fixed or evaluated dynamically from the source and battlefield state.
 * <p>
 * This is a replacement effect (MTG Rule 614.1c) — it modifies how the creature
 * enters the battlefield rather than triggering after the fact. "Other" is handled
 * implicitly: the source is already on the battlefield while the affected creature is
 * still entering, and a creature entering simultaneously with the source does not see
 * the source's replacement effect (CR 614.12).
 * Floated on a player by a resolution ({@link GrantStaticEffectToPlayerEffect}: "each creature you control enters
 * with an additional +1/+1 counter on it" this turn, Zameck Guildmage), it applies to every creature that enters under that
 * player's control, whatever becomes of the source.
 * <p>
 * Used by cards like Sage of Fables ("Each other Wizard creature you control enters
 * with an additional +1/+1 counter on it.") and Giada, Font of Hope (where the
 * amount is the number of Angels already controlled).
 * <p>
 * A {@code null} {@code subtype} means "the creature type chosen as the source entered"
 * — the effect then reads the source permanent's {@code chosenSubtype} and applies to
 * nothing while no type has been chosen. Pair it with a
 * a static {@link ChooseSubtypeOnEnterEffect} (Metallic Mimic).
 */
public record ControlledCreaturesEnterWithAdditionalCountersEffect(
        CardSubtype subtype,
        DynamicAmount count,
        boolean allCreatures,
        boolean creaturesOfSubtypeOnly
) implements CardEffect {

    public ControlledCreaturesEnterWithAdditionalCountersEffect(CardSubtype subtype, DynamicAmount count,
                                                                boolean allCreatures) {
        this(subtype, count, allCreatures, false);
    }

    /** "Each other [subtype] you control": any permanent of the subtype, a noncreature Kindred one too. */
    public ControlledCreaturesEnterWithAdditionalCountersEffect(CardSubtype subtype, DynamicAmount count) {
        this(subtype, count, false);
    }

    /** "Each other [subtype] you control": any permanent of the subtype, a noncreature Kindred one too. */
    public ControlledCreaturesEnterWithAdditionalCountersEffect(CardSubtype subtype, int count) {
        this(subtype, new Fixed(count), false);
    }

    /**
     * "Each other [subtype] creature you control": only a permanent that is a creature as it would exist on the
     * battlefield (CR 614.12), so a noncreature Kindred permanent of the subtype gets none.
     */
    public ControlledCreaturesEnterWithAdditionalCountersEffect creatures() {
        return new ControlledCreaturesEnterWithAdditionalCountersEffect(subtype, count, allCreatures, true);
    }

    /**
     * "Each other creature you control of the chosen type enters with {@code count}
     * additional +1/+1 counters on it."
     */
    public static ControlledCreaturesEnterWithAdditionalCountersEffect ofChosenSubtype(int count) {
        return new ControlledCreaturesEnterWithAdditionalCountersEffect(null, count).creatures();
    }

    /**
     * "Each other creature you control enters with {@code count} additional +1/+1 counters": the
     * entering permanent is a creature as it would exist on the battlefield (CR 614.12), so a
     * noncreature artifact under March of the Machines counts and a face-down permanent is a creature.
     */
    public static ControlledCreaturesEnterWithAdditionalCountersEffect forAllCreatures(DynamicAmount count) {
        return new ControlledCreaturesEnterWithAdditionalCountersEffect(null, count, true);
    }
}
