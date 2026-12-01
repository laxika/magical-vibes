package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardColor;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * "[Permanents] become [colors]" made by a resolving spell or ability: a layer-5 color-changing effect (CR 613.1e)
 * for {@link #duration}. The permanents are those {@link #subject} names as it resolves, kept for the effect's whole
 * duration (CR 611.2c); "becomes [color]" with no stated duration lasts until the end of the game (CR 611.2a,
 * {@link Duration#PERMANENT}).
 *
 * <p>The new colors replace all previous colors (CR 105.3) unless {@link #additive}: "becomes blue in addition to its
 * other colors" (Indigo Faerie). An empty fixed set is "becomes colorless".
 *
 * <p>{@link #choice} says where the colors come from:
 * <ul>
 *   <li>{@link ColorChoice#FIXED}: {@link #colors} as written ("becomes all colors", "becomes blue"); an empty set is
 *       "becomes colorless".</li>
 *   <li>{@link ColorChoice#ONE_OR_MORE}: "the color or colors of your choice" (Prismwake Merrow, Prismatic Lace).</li>
 *   <li>{@link ColorChoice#ONE}: "the color of your choice" (Sway of Illusion, Wild Mongrel). A color an earlier
 *       {@code ChooseColorAtResolutionEffect} of the same resolution chose is used instead of asking (Mondo
 *       Gecko).</li>
 * </ul>
 * A chosen form asks its controller as it resolves, once for everything it names, and asks nothing when it names
 * nothing. The colors applied, chosen or fixed, are floated as a {@link ColorChoice#FIXED} instance of this record,
 * which the CR 613 layered pass applies at its own timestamp (see {@code LayerSystemService.applyL5Instance}).
 *
 * <p>Spells: {@link Subjects#targetSpell()} is "target spell becomes [color]" (Ersatz Gnomes, Vodalian Mystic), and
 * {@link #canTargetSpell} (built by {@link #orTargetSpell()}) makes {@link Subjects#target()} "target spell or
 * permanent" (the lace instants, Blind Seer). A color set on a permanent spell carries onto the permanent it becomes
 * (CR 400.7a). An additive change has fixed colors and can't name a spell.
 *
 * <p>The no-argument form is "target permanent becomes the color or colors of your choice until end of turn".
 */
public record BecomeColorsEffect(Set<CardColor> colors, PermanentSubject subject, Duration duration,
                                 ColorChoice choice, boolean additive, boolean canTargetSpell) implements CardEffect {

    /** Where the colors of a {@link BecomeColorsEffect} come from. */
    public enum ColorChoice {
        /** The colors the record carries. */
        FIXED,
        /** One color the controller chooses. */
        ONE,
        /** One or more colors the controller chooses. */
        ONE_OR_MORE
    }

    public BecomeColorsEffect {
        colors = new LinkedHashSet<>(colors);
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(duration, "duration");
        Objects.requireNonNull(choice, "choice");
        if (canTargetSpell && !(subject instanceof PermanentSubject.Target)) {
            throw new IllegalArgumentException("Only a target permanent can also be a target spell: " + subject);
        }
        if (additive && (choice != ColorChoice.FIXED || canTargetSpell
                || subject instanceof PermanentSubject.TargetSpell)) {
            throw new IllegalArgumentException("An additive color change has fixed colors and names no spell");
        }
    }

    public BecomeColorsEffect(Set<CardColor> colors, PermanentSubject subject, Duration duration,
                              ColorChoice choice) {
        this(colors, subject, duration, choice, false, false);
    }

    /** "Target permanent becomes the color or colors of your choice until end of turn". */
    public BecomeColorsEffect() {
        this(Set.of(), Subjects.target(), Duration.UNTIL_END_OF_TURN, ColorChoice.ONE_OR_MORE);
    }

    /**
     * The floated instance: the permanent it is anchored on is exactly {@code colors} (none: colorless), or, when
     * {@code additive}, gains them.
     */
    public BecomeColorsEffect(Set<CardColor> colors, boolean additive) {
        this(colors, Subjects.target(), Duration.UNTIL_END_OF_TURN, ColorChoice.FIXED, additive, false);
    }

    /** The floated setter: the permanent it is anchored on is exactly {@code colors} (none: colorless). */
    public BecomeColorsEffect(Set<CardColor> colors) {
        this(colors, false);
    }

    /** "[Subject] becomes the color or colors of your choice", for {@code duration}. */
    public static BecomeColorsEffect chosenColors(PermanentSubject subject, Duration duration) {
        return new BecomeColorsEffect(Set.of(), subject, duration, ColorChoice.ONE_OR_MORE);
    }

    /** "[Subject] becomes the color of your choice", for {@code duration}. */
    public static BecomeColorsEffect chosenColor(PermanentSubject subject, Duration duration) {
        return new BecomeColorsEffect(Set.of(), subject, duration, ColorChoice.ONE);
    }

    /** "[Subject] becomes [colors]" (no colors: "becomes colorless"), for {@code duration}. */
    public static BecomeColorsEffect fixed(Set<CardColor> colors, PermanentSubject subject, Duration duration) {
        return new BecomeColorsEffect(colors, subject, duration, ColorChoice.FIXED);
    }

    /** "[Subject] becomes [color]", replacing its colors, for {@code duration}. */
    public static BecomeColorsEffect of(CardColor color, PermanentSubject subject, Duration duration) {
        return fixed(Set.of(color), subject, duration);
    }

    /** "[Subject] becomes colorless", for {@code duration}. */
    public static BecomeColorsEffect colorless(PermanentSubject subject, Duration duration) {
        return fixed(Set.of(), subject, duration);
    }

    /** "[Subject] becomes [color] in addition to its other colors", for {@code duration}. */
    public static BecomeColorsEffect inAddition(CardColor color, PermanentSubject subject, Duration duration) {
        return new BecomeColorsEffect(Set.of(color), subject, duration, ColorChoice.FIXED, true, false);
    }

    /** The same change of "target spell or permanent": a target that is a spell on the stack is changed too. */
    public BecomeColorsEffect orTargetSpell() {
        return new BecomeColorsEffect(colors, subject, duration, choice, additive, true);
    }

    @Override
    public TargetSpec targetSpec() {
        if (subject instanceof PermanentSubject.TargetSpell) {
            return TargetSpec.benign(TargetPredicates.spellOnStack());
        }
        if (subject.declaresPlayerTarget()) {
            return TargetSpec.benign(TargetPredicates.player());
        }
        if (!subject.declaresTarget()) {
            return TargetSpec.NONE;
        }
        return TargetSpec.benign(canTargetSpell
                ? TargetPredicates.anyOf(TargetPredicates.permanent(), TargetPredicates.spellOnStack())
                : TargetPredicates.permanent());
    }
}
