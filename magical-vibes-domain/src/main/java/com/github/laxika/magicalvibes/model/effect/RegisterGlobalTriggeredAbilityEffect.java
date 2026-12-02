package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.AbilityEffects;

import java.util.Objects;

/**
 * Registers a global triggered ability for a stated duration: "this turn, whenever …" ({@code UNTIL_END_OF_TURN}),
 * "until your next turn, whenever …" ({@code UNTIL_YOUR_NEXT_TURN}, Vraska the Unseen, Don't Move) or "until the end of
 * your next turn, whenever …" ({@code UNTIL_END_OF_YOUR_NEXT_TURN}, Season of the Bold). This is used for
 * effects that watch an event across all players' permanents and therefore cannot be stored on one permanent; the
 * ability triggers every time its event occurs within the duration (CR 603.7b), or, {@link #nextThisTurn}, only the
 * next time ("when you next cast a creature spell this turn, ..."). A mana ability registers it too (Magus Lucea Kane,
 * Yuna, Grand Summoner), with the permanent as its source.
 *
 * <p>The ability's watched player ("that player" of its filters and effects) is the player the resolving ability
 * targets, or the one {@code watched} names: "until the end of defending player's next turn, that player gets two rad
 * counters whenever they cast a spell" ({@link #untilEndOfNextTurnOf}, Nuka-Nuke Launcher) watches the defending player
 * and lasts through the end of that player's next turn.
 *
 * @param grantedAbility the delayed triggered ability
 * @param duration       how long it lasts: until end of turn, until the controller's next turn begins, or until the end
 *                       of the controller's (with {@code watched}, the watched player's) next turn
 * @param next           whether it triggers only the next time its event occurs this turn and is then used up
 *                       (CR 603.7b); only until end of turn
 * @param watched        the player the ability watches, read as it is registered, whose next turn's end ends it;
 *                       {@code null} for the resolving ability's player target, if any, and the controller's turn
 */
public record RegisterGlobalTriggeredAbilityEffect(Ability grantedAbility, Duration duration, boolean next,
                                                   PlayerSubject watched)
        implements CardEffect {

    public RegisterGlobalTriggeredAbilityEffect {
        Objects.requireNonNull(duration, "duration");
        if (!Duration.UNTIL_END_OF_TURN.equals(duration) && !Duration.UNTIL_YOUR_NEXT_TURN.equals(duration)
                && !Duration.UNTIL_END_OF_YOUR_NEXT_TURN.equals(duration)) {
            throw new IllegalArgumentException("A global triggered ability lasts until end of turn, until your next "
                    + "turn or until the end of your next turn: " + duration);
        }
        if (next && !Duration.UNTIL_END_OF_TURN.equals(duration)) {
            throw new IllegalArgumentException("A \"when you next ... this turn\" ability lasts until end of turn");
        }
        if (watched != null && (!Duration.UNTIL_END_OF_YOUR_NEXT_TURN.equals(duration) || watched.declaresTarget())) {
            throw new IllegalArgumentException("A named watched player is no target and the ability lasts until the "
                    + "end of their next turn: " + watched);
        }
    }

    /** {@code grantedAbility} for {@code duration}, triggering every time its event occurs or only the next time. */
    public RegisterGlobalTriggeredAbilityEffect(Ability grantedAbility, Duration duration, boolean next) {
        this(grantedAbility, duration, next, null);
    }

    /** {@code grantedAbility} for {@code duration}, triggering every time its event occurs. */
    public RegisterGlobalTriggeredAbilityEffect(Ability grantedAbility, Duration duration) {
        this(grantedAbility, duration, false);
    }

    /** {@code grantedAbility} until end of turn. */
    public RegisterGlobalTriggeredAbilityEffect(Ability grantedAbility) {
        this(grantedAbility, Duration.UNTIL_END_OF_TURN);
    }

    /**
     * "When you next [event] this turn, [effect]": {@code grantedAbility} triggers only the next time its event occurs
     * this turn, or the first of its events to occur, and ends with the turn if none has (CR 603.7b).
     */
    public static RegisterGlobalTriggeredAbilityEffect nextThisTurn(Ability grantedAbility) {
        return new RegisterGlobalTriggeredAbilityEffect(grantedAbility, Duration.UNTIL_END_OF_TURN, true);
    }

    /** "Until your next turn, [grantedAbility]": it ends as its controller's next turn begins. */
    public static RegisterGlobalTriggeredAbilityEffect untilYourNextTurn(Ability grantedAbility) {
        return new RegisterGlobalTriggeredAbilityEffect(grantedAbility, Duration.UNTIL_YOUR_NEXT_TURN);
    }

    /** "Until the end of your next turn, [grantedAbility]": it ends with its controller's next turn's cleanup. */
    public static RegisterGlobalTriggeredAbilityEffect untilEndOfYourNextTurn(Ability grantedAbility) {
        return new RegisterGlobalTriggeredAbilityEffect(grantedAbility, Duration.UNTIL_END_OF_YOUR_NEXT_TURN);
    }

    /**
     * "Until the end of [that player]'s next turn, [grantedAbility]": it watches the player {@code player} names as it
     * is registered ("defending player"), and ends with that player's next turn's cleanup.
     */
    public static RegisterGlobalTriggeredAbilityEffect untilEndOfNextTurnOf(PlayerSubject player,
                                                                           Ability grantedAbility) {
        return new RegisterGlobalTriggeredAbilityEffect(grantedAbility, Duration.UNTIL_END_OF_YOUR_NEXT_TURN, false,
                Objects.requireNonNull(player, "player"));
    }

    /** The effect of {@link #grantedAbility}, or {@code null} when there is none. */
    public CardEffect triggeredEffect() {
        return grantedAbility == null ? null : AbilityEffects.effectsOf(grantedAbility).getFirst();
    }
}
