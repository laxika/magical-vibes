package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * What a prevention effect does besides preventing damage, once for all the damage it prevented at once (CR 615.5).
 * The effects are resolved as the prevention's own: their event value is that damage, {@code triggering()} is the
 * permanent {@code each} names, {@code triggeringPlayer()} the player who controls the source of the damage or, for each
 * recipient, the one it would be dealt to or whose permanent it would be dealt to, and
 * {@code target()} the target the spell or ability chose for them.
 *
 * @param effects            what happens, in order
 * @param each               what it happens once for
 * @param timing             when it happens
 * @param evenIfNotPrevented whether it counts the damage that can't be prevented too, because the text doesn't say
 *                           "prevented this way" ("prevent that damage and put that many counters on it", CR 615.12)
 * @param optional           whether its controller may choose not to do it
 * @param sources            only damage from matching sources counts ("if damage from a red source is prevented this
 *                           way"), or {@code null} for any
 * @param targetId           once in force, the target chosen for the effects, or {@code null}
 * @param card               once in force, the card the effects are of, or {@code null}
 * @param spellStay          once a spell put it in force, which of {@code card}'s stays in a graveyard the spell knew of;
 *                           or -1
 */
public record PreventionRider(List<CardEffect> effects, Each each, Timing timing, boolean evenIfNotPrevented, boolean optional,
                              PermanentPredicate sources, UUID targetId, Card card,
                              long spellStay) {

    /** What the effects happen once for. */
    public enum Each {
        /** All the damage prevented at once; {@code triggering()} is its source when there is one. */
        EVENT,
        /** The damage prevented for each source; {@code triggering()} is the source, if it is a permanent. */
        SOURCE,
        /** The damage prevented for each recipient; {@code triggering()} is the permanent, if it is one. */
        RECIPIENT
    }

    /** When the effects happen. */
    public enum Timing {
        /** Right after the damage event. */
        IMMEDIATELY,
        /** "At the beginning of the next end step", for all the damage prevented until then. */
        NEXT_END_STEP
    }

    public PreventionRider {
        effects = List.copyOf(effects);
        Objects.requireNonNull(each, "each");
        Objects.requireNonNull(timing, "timing");
    }

    /** {@code effects}, once for all the damage prevented at once. */
    public static PreventionRider of(CardEffect... effects) {
        return new PreventionRider(List.of(effects), Each.EVENT, Timing.IMMEDIATELY, false, false, null, null, null, -1);
    }

    /** {@code effects} for each permanent ({@code triggering()}) or player the damage would have been dealt to. */
    public static PreventionRider forEachRecipient(CardEffect... effects) {
        return new PreventionRider(List.of(effects), Each.RECIPIENT, Timing.IMMEDIATELY, false, false, null, null, null, -1);
    }

    /** {@code effects} for each source whose damage was prevented, named by {@code triggering()} if a permanent. */
    public static PreventionRider forEachSource(CardEffect... effects) {
        return new PreventionRider(List.of(effects), Each.SOURCE, Timing.IMMEDIATELY, false, false, null, null, null, -1);
    }

    /** This for "that damage", whether or not it could be prevented. */
    public PreventionRider countingUnpreventable() {
        return new PreventionRider(effects, each, timing, true, optional, sources, targetId, card, spellStay);
    }

    /** "You may" have this happen: its controller chooses once the damage is prevented. */
    public PreventionRider mayDo() {
        return withOptional(true);
    }

    /** This once its controller chose to do it. */
    public PreventionRider accepted() {
        return withOptional(false);
    }

    private PreventionRider withOptional(boolean may) {
        return new PreventionRider(effects, each, timing, evenIfNotPrevented, may, sources, targetId, card, spellStay);
    }

    /** This at the beginning of the next end step instead. */
    public PreventionRider atNextEndStep() {
        return new PreventionRider(effects, each, Timing.NEXT_END_STEP, evenIfNotPrevented, optional, sources, targetId, card, spellStay);
    }

    /** This only for damage from sources matching {@code filter}. */
    public PreventionRider ifFrom(PermanentPredicate filter) {
        return new PreventionRider(effects, each, timing, evenIfNotPrevented, optional, filter, targetId, card, spellStay);
    }

    /** This doing {@code newEffects} instead. */
    public PreventionRider doing(List<CardEffect> newEffects) {
        return new PreventionRider(newEffects, each, timing, evenIfNotPrevented, optional, sources, targetId, card, spellStay);
    }

    /** This as it is in force: {@code newCard}'s, with the target chosen for its effects. */
    public PreventionRider inForceAs(Card newCard, UUID newTargetId) {
        return new PreventionRider(effects, each, timing, evenIfNotPrevented, optional, sources, newTargetId, newCard, -1);
    }

    /** This put in force by a spell that knew of its card's stays in a graveyard up to {@code stay}. */
    public PreventionRider ofSpell(long stay) {
        return new PreventionRider(effects, each, timing, evenIfNotPrevented, optional, sources, targetId, card, stay);
    }

    /** The target the effects declare, or {@link TargetSpec#NONE}. */
    TargetSpec targetSpec() {
        return effects.stream().map(CardEffect::targetSpec).filter(spec -> spec.declaredTarget() != null)
                .findFirst().orElse(TargetSpec.NONE);
    }
}
