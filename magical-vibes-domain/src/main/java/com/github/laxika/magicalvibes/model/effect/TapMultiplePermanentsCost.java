package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.PaidWith;
import com.github.laxika.magicalvibes.model.Takes;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CountWords;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Cost that taps {@code count} untapped permanents matching {@code filter} ("Tap five untapped
 * Myr you control"). In an activated ability, the count is evaluated when the cost handler is
 * built, so an {@link XValue} amount expresses "Tap X untapped Knights you control" (Aryel,
 * Knight of Windgrace) with the X the player announced at activation. Spell-slot uses require a
 * fixed count and carry their selected permanents in the cast request's multi-permanent field.
 *
 * <p>A count of one covers "Tap an untapped [permanent] you control" ("Tap another untapped creature you
 * control" with {@code excludeSource}). Tapping another permanent is not a {T} cost of that permanent, so the
 * summoning-sickness rule (CR 302.6) never stops a creature from being tapped this way.
 *
 * <p>Replaces the former {@code TapXPermanentsCost} and {@code TapCreatureCost}.
 *
 * @param count         how many permanents must be tapped
 * @param filter        which permanents qualify
 * @param excludeSource whether the ability's own source permanent is excluded from the choices
 *                      (set this when the ability also has {@code requiresTap = true})
 * @param tracksChosenPermanents whether the chosen permanents are retained on the ability's stack
 *                                entry for a later effect in that ability; with a fixed count of one the
 *                                permanent is also the entry's chosen permanent, whose power
 *                                {@code ChosenPermanentPower} reads ("the creature tapped this way")
 * @param description   the kind of permanent tapped as the text names it, read with the count ("creature",
 *                      "artifacts and/or creatures"), for the prompts and log lines of a cost paid as an effect
 *                      resolves; {@code null} reads "permanent"
 * @param station       whether this is a Spacecraft's or Planet's station cost: tapping a creature for it
 *                      fires the source's "whenever ... becomes stationed" abilities
 */
public record TapMultiplePermanentsCost(DynamicAmount count, PermanentPredicate filter, boolean excludeSource,
                                        boolean tracksChosenPermanents, @RulesTextLabel String description,
                                        boolean station)
        implements CostEffect {

    public TapMultiplePermanentsCost(DynamicAmount count, PermanentPredicate filter, boolean excludeSource,
                                     boolean tracksChosenPermanents, String description) {
        this(count, filter, excludeSource, tracksChosenPermanents, description, false);
    }

    public TapMultiplePermanentsCost(DynamicAmount count, PermanentPredicate filter, boolean excludeSource,
                                     boolean tracksChosenPermanents) {
        this(count, filter, excludeSource, tracksChosenPermanents, null);
    }

    public TapMultiplePermanentsCost(int count, PermanentPredicate filter) {
        this(new Fixed(count), filter, false, false);
    }

    public TapMultiplePermanentsCost(int count, PermanentPredicate filter, boolean excludeSource) {
        this(new Fixed(count), filter, excludeSource, false);
    }

    public TapMultiplePermanentsCost(int count, PermanentPredicate filter, boolean excludeSource,
                                     boolean tracksChosenPermanents) {
        this(new Fixed(count), filter, excludeSource, tracksChosenPermanents);
    }

    public TapMultiplePermanentsCost(DynamicAmount count, PermanentPredicate filter, boolean excludeSource) {
        this(count, filter, excludeSource, false);
    }

    /** This cost naming the kind of permanent it taps ({@link #description()}). */
    public TapMultiplePermanentsCost withDescription(String description) {
        return new TapMultiplePermanentsCost(count, filter, excludeSource, tracksChosenPermanents, description,
                station);
    }

    /** This cost as a station cost ({@link #station()}). */
    public TapMultiplePermanentsCost asStation() {
        return new TapMultiplePermanentsCost(count, filter, excludeSource, tracksChosenPermanents, description, true);
    }

    /** What tapping {@code count} permanents taps, as a sentence names it: "an untapped Vampire", "two untapped lands". */
    public String phrase(int count) {
        return count == 1 ? "an untapped " + (description == null ? "permanent" : description)
                : CountWords.of(count) + " untapped " + (description == null ? "permanents" : description);
    }

    /** How many permanents it taps, or 0 when that is counted as the cost is paid ("tap X untapped Knights"). */
    public int fixedCount() {
        return count instanceof Fixed fixed ? fixed.value() : 0;
    }

    /** Whether the one permanent this cost taps is the stack entry's chosen permanent ("the creature tapped this way"). */
    public boolean tracksSingleTappedPermanent() {
        return tracksChosenPermanents && fixedCount() == 1;
    }

    @Override
    public PermanentPredicate consumedPermanentFilter() {
        return filter;
    }

    @Override
    public DynamicAmount tappedPermanentCount() {
        return count;
    }

    @Override
    public boolean excludesSourceFromConsumedPermanents() {
        return excludeSource;
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.permanents(CostAction.TAP,
                "Tap " + (count instanceof Fixed fixed ? phrase(fixed.value()) : "untapped permanents"),
                count instanceof Fixed fixed ? fixed.value() : PaidWith.OPEN, Takes.ANY)
                .includingX(count instanceof XValue);
    }
}
