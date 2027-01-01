package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;

/**
 * What an effect that creates tokens does with them beside giving them their characteristics: how they enter, what they
 * gain and when they are exiled or sacrificed again. None of it is part of a token's copiable values, and all of it
 * applies as well to the tokens a replacement effect adds to that creation or puts in its place.
 *
 * @param tapped       they enter tapped
 * @param attacking    they enter attacking; "tapped and attacking" is both
 * @param attackTarget what they attack when the effect says so ("that's attacking that player"); {@code null} when
 *                     their controller chooses (CR 508.4), and when they don't enter attacking
 * @param counters     the counters each of them enters with, measured as the effect resolves
 * @param gains        the keywords they gain ("that token gains haste")
 * @param gainsFor     how long they have those keywords: {@link Duration#PERMANENT}, or
 *                     {@link Duration#UNTIL_END_OF_TURN}
 * @param gainedAbilities the other abilities they gain for as long as they exist ("it gains 'When this token dies, draw
 *                     a card'")
 * @param later        what happens to them later ("exile it at the beginning of the next end step"); {@code null} for
 *                     nothing
 */
public record TokenInstructions(
        boolean tapped,
        boolean attacking,
        AttackTargetRestriction attackTarget,
        Map<CounterType, DynamicAmount> counters,
        Set<Keyword> gains,
        Duration gainsFor,
        List<Ability> gainedAbilities,
        DelayedPermanentActionKind later
) {

    /** The tokens are created and nothing more. */
    public static final TokenInstructions NONE =
            new TokenInstructions(false, false, null, Map.of(), Set.of(), Duration.PERMANENT, List.of(), null);

    public TokenInstructions {
        counters = Map.copyOf(counters);
        gains = Set.copyOf(gains);
        gainedAbilities = List.copyOf(gainedAbilities);
        if (attackTarget != null && !attacking) {
            throw new IllegalArgumentException("Only a token created attacking has a stated attack target");
        }
    }

    public TokenInstructions withTapped(boolean nowTapped) {
        return new TokenInstructions(nowTapped, attacking, attackTarget, counters, gains, gainsFor, gainedAbilities, later);
    }

    public TokenInstructions withAttacking(boolean nowAttacking) {
        return new TokenInstructions(tapped, nowAttacking, nowAttacking ? attackTarget : null, counters, gains, gainsFor,
                gainedAbilities, later);
    }

    /** The tokens enter attacking {@code player} ("that's attacking that player", CR 508.4). */
    public TokenInstructions attacking(PlayerSubject player) {
        return attacking(AttackTargetRestriction.player(player));
    }

    /** The tokens enter attacking what {@code target} names ("that player or a planeswalker they control"). */
    public TokenInstructions attacking(AttackTargetRestriction target) {
        return new TokenInstructions(tapped, true, target, counters, gains, gainsFor, gainedAbilities, later);
    }

    /** The tokens enter with {@code count} {@code type} counters and no other counters. */
    public TokenInstructions withCounters(CounterType type, DynamicAmount count) {
        return withCounters(Map.of(type, count));
    }

    /** The tokens enter with {@code newCounters} and no other counters. */
    public TokenInstructions withCounters(Map<CounterType, DynamicAmount> newCounters) {
        return new TokenInstructions(tapped, attacking, attackTarget, newCounters, gains, gainsFor, gainedAbilities, later);
    }

    public TokenInstructions gaining(Set<Keyword> keywords, Duration duration) {
        return new TokenInstructions(tapped, attacking, attackTarget, counters, keywords, duration,
                gainedAbilities, later);
    }

    /** The tokens gain {@code abilities} for as long as they exist. */
    public TokenInstructions gaining(Ability... abilities) {
        return new TokenInstructions(tapped, attacking, attackTarget, counters, gains, gainsFor, List.of(abilities),
                later);
    }

    public TokenInstructions withLater(DelayedPermanentActionKind action) {
        return new TokenInstructions(tapped, attacking, attackTarget, counters, gains, gainsFor, gainedAbilities,
                action);
    }

    /** These instructions with each count of counters evaluated by {@code evaluation}; a count below 1 is left out. */
    public TokenInstructions measured(ToIntFunction<DynamicAmount> evaluation) {
        if (counters.isEmpty()) {
            return this;
        }
        Map<CounterType, DynamicAmount> measured = new EnumMap<>(CounterType.class);
        counters.forEach((type, count) -> {
            int value = evaluation.applyAsInt(count);
            if (value > 0) {
                measured.put(type, new Fixed(value));
            }
        });
        return withCounters(measured);
    }

    /** The counters each token enters with, which are {@link #measured} by then. */
    public Map<CounterType, Integer> measuredCounters() {
        Map<CounterType, Integer> measured = new EnumMap<>(CounterType.class);
        counters.forEach((type, count) -> {
            if (!(count instanceof Fixed fixed)) {
                throw new IllegalStateException("Count the counters before the token enters with them: " + count);
            }
            if (fixed.value() > 0) {
                measured.put(type, fixed.value());
            }
        });
        return measured;
    }
}
