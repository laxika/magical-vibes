package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Sets the base power and toughness of the affected permanents to the given values.
 * Modifiers (counters, static boosts) still apply on top of the new base values (CR 613, layer 7b).
 *
 * <p>Two pipelines share this record, discriminated by {@code subject}:
 * <ul>
 *   <li>{@link Subjects#target()} — one-shot, resolves off the stack and sets the targeted
 *       permanent's base P/T <em>until end of turn</em> (e.g. Diminish, Quandrix Charm).
 *       Handled by the normalfx {@code SetBasePowerToughnessEffectHandler}.</li>
 *   <li>{@link Subjects#source()} — one-shot, resolves off the stack and sets the <em>source's</em>
 *       base P/T until end of turn for a non-targeting ability ("this creature has base power and
 *       toughness X/Y until end of turn", e.g. Marsh Flitter). Also handled by the normalfx handler.</li>
 *   <li>Any other subject (e.g. {@link Subjects#attachedCreature()}) — a continuous STATIC
 *       effect setting base P/T for as long as it applies (e.g. Deep Freeze, Darksteel Mutation).
 *       Handled by the staticfx {@code SetBasePowerToughnessStaticEffectHandler}.</li>
 * </ul>
 *
 * <p>A {@code null} component means "leave that base value alone" — "has base toughness 1"
 * (Chariot of the Sun) sets only the 7b toughness component and keeps the creature's printed
 * power. Partial setters are supported by both the one-shot and continuous static pipelines.
 *
 * @param power     the base power to set, or {@code null} to leave base power unchanged
 * @param toughness the base toughness to set, or {@code null} to leave base toughness unchanged
 * @param subject     which permanents are affected ({@code TARGET} for the one-shot until-EOT usage,
 *                  {@code ENCHANTED_CREATURE}/{@code EQUIPPED_CREATURE}/etc. for continuous static)
 * @param duration  how long a one-shot target or self setter remains active
 * @param filter    optional permanent predicate for continuous static scopes
 * @param sameAbilityEarlierPart for a continuous static setter that is the layer 7b part of one ability
 *                  whose layer 3 or 4 part is another effect on the same card (Graaz's "are Juggernauts ...
 *                  and have base power and toughness 5/3"), that earlier effect (the instance in the
 *                  card's STATIC slot, possibly a {@link ConditionalEffect} wrapper); {@code null}
 *                  otherwise. CR 613.6: once the earlier part has applied to an object, this setter
 *                  keeps applying to it even if the source's abilities are removed in layer 6.
 */
public record SetBasePowerToughnessEffect(Integer power, Integer toughness, PermanentSubject subject,
                                           Duration duration, PermanentPredicate filter,
                                           CardEffect sameAbilityEarlierPart) implements SameAbilityPart {

    public SetBasePowerToughnessEffect(Integer power, Integer toughness, PermanentSubject subject,
                                       Duration duration, PermanentPredicate filter) {
        this(power, toughness, subject, duration, filter, null);
    }

    /**
     * Marks this continuous static setter as the layer 7b part of the same ability as
     * {@code earlierPart} (see {@link #sameAbilityEarlierPart}).
     */
    public SetBasePowerToughnessEffect partOfSameAbilityAs(CardEffect earlierPart) {
        return new SetBasePowerToughnessEffect(power, toughness, subject, duration, filter, earlierPart);
    }

    public SetBasePowerToughnessEffect(Integer power, Integer toughness, PermanentSubject subject) {
        this(power, toughness, subject, Duration.UNTIL_END_OF_TURN, null);
    }

    public SetBasePowerToughnessEffect(Integer power, Integer toughness, PermanentSubject subject,
                                       Duration duration) {
        this(power, toughness, subject, duration, null);
    }

    /** Convenience constructor for a filtered continuous static setter. */
    public SetBasePowerToughnessEffect(Integer power, Integer toughness, PermanentSubject subject,
                                       PermanentPredicate filter) {
        this(power, toughness, subject, Duration.STATIC, filter);
    }

    /**
     * Convenience constructor for the one-shot "target creature has base power and toughness X/Y
     * until end of turn" usage.
     */
    public SetBasePowerToughnessEffect(int power, int toughness) {
        this(power, toughness, Subjects.target());
    }

    /** One-shot setter with a resolution-time predicate over the target. */
    public SetBasePowerToughnessEffect(int power, int toughness, Duration duration,
                                       PermanentPredicate filter) {
        this(power, toughness, Subjects.target(), duration, filter);
    }

    /**
     * One-shot "target creature has base toughness X until end of turn" — base power untouched.
     */
    public static SetBasePowerToughnessEffect toughnessOnly(int toughness) {
        return new SetBasePowerToughnessEffect(null, toughness, Subjects.target());
    }

    /**
     * One-shot "target creature has base power X until end of turn" — base toughness untouched.
     */
    public static SetBasePowerToughnessEffect powerOnly(int power) {
        return new SetBasePowerToughnessEffect(power, null, Subjects.target());
    }

    /** One-shot "target creature has base power and toughness 4/4" indefinitely. */
    public static SetBasePowerToughnessEffect indefinitely(int power, int toughness) {
        return new SetBasePowerToughnessEffect(power, toughness, Subjects.target(),
                Duration.PERMANENT);
    }

    @Override
    public TargetSpec targetSpec() {
        return switch (subject) {
            case PermanentSubject.Target ignored -> TargetSpec.benign(filter != null
                    || Duration.PERMANENT.equals(duration)
                    ? TargetPredicates.permanent()
                    : TargetPredicates.creature());
            case PermanentSubject.ControlledBy set when set.declaresPlayerTarget() ->
                    TargetSpec.benign(TargetPredicates.player());
            default -> TargetSpec.NONE;
        };
    }
}
