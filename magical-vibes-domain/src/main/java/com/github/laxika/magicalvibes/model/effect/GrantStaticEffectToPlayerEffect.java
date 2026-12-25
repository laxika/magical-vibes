package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;
import java.util.Set;

/**
 * Stamps a static effect onto each player {@code player} names as a player-scoped floating effect for {@code duration}:
 * "until end of turn" (Web of Inertia, Yusri, Fortune's Flame, Angel of Grace), "this combat" (Mirri, Weatherlight
 * Duelist's "each opponent can't block with more than one creature"), "until your next turn" (Teferi's Protection, Fixed
 * Point in Time), "until a player planeswalks" (Agyrem, Celestine Reef), "for the rest of the game" (Truth or Dare,
 * {@link Duration#PERMANENT}, CR 611.2a), "during target player's next turn" (Taunt,
 * {@link Duration#DURING_AFFECTED_PLAYERS_NEXT_TURN}, waiting until that turn begins) or "for as long as this creature remains on the battlefield" (Stromgald Spy,
 * {@link Duration#WHILE_SOURCE_REMAINS}: a source that has already left begins nothing, CR 611.2b). Except for the last,
 * the stamped effect is independent of the source's continued presence; a reader asks for the player's floating copy
 * ({@code GameData.hasFloatingEffectOnPlayer},
 * {@code floatingEffectsOnPlayer}) beside the battlefield's static abilities. "Until your next turn" counts from the
 * ability's controller and ends as that turn begins. A target player ({@link Subjects#targetPlayer()}) is a harmful
 * player target.
 *
 * <p>A rule about a set of creatures that changes no characteristic is floated here with the set in its payload ("each
 * creature your opponents control blocks this turn if able"): the reader judges it from the effect's controller each
 * time, so it binds creatures that arrive later (CR 611.2c).
 *
 * @param staticEffect static effect to apply to the player's scope
 * @param player       who gets it; the ability's controller by default
 * @param duration     how long it lasts
 */
public record GrantStaticEffectToPlayerEffect(CardEffect staticEffect, PlayerSubject player, Duration duration)
        implements CardEffect {

    private static final Set<Duration> DURATIONS =
            Set.of(Duration.UNTIL_END_OF_TURN, Duration.UNTIL_END_OF_COMBAT, Duration.UNTIL_YOUR_NEXT_TURN,
                    Duration.UNTIL_PLANESWALK, Duration.PERMANENT, Duration.WHILE_SOURCE_REMAINS,
                    Duration.DURING_AFFECTED_PLAYERS_NEXT_TURN);

    public GrantStaticEffectToPlayerEffect {
        Objects.requireNonNull(staticEffect, "staticEffect");
        Objects.requireNonNull(player, "player");
        if (!DURATIONS.contains(duration)) {
            throw new IllegalArgumentException("No player-scoped static grant lasts " + duration);
        }
    }

    /** The controller has {@code staticEffect} until end of turn. */
    public static GrantStaticEffectToPlayerEffect untilEndOfTurn(CardEffect staticEffect) {
        return new GrantStaticEffectToPlayerEffect(staticEffect, Subjects.you(), Duration.UNTIL_END_OF_TURN);
    }

    /** The controller has {@code staticEffect} until their next turn. */
    public static GrantStaticEffectToPlayerEffect untilYourNextTurn(CardEffect staticEffect) {
        return new GrantStaticEffectToPlayerEffect(staticEffect, Subjects.you(), Duration.UNTIL_YOUR_NEXT_TURN);
    }

    /** The controller has {@code staticEffect} until a player planeswalks. */
    public static GrantStaticEffectToPlayerEffect untilPlaneswalk(CardEffect staticEffect) {
        return new GrantStaticEffectToPlayerEffect(staticEffect, Subjects.you(), Duration.UNTIL_PLANESWALK);
    }

    @Override
    public TargetSpec targetSpec() {
        return player.declaresTarget() ? TargetSpec.harmful(TargetPredicates.player()) : TargetSpec.NONE;
    }
}
