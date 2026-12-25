package com.github.laxika.magicalvibes.model.effect;

/**
 * The players {@code players} names can't lose life, which includes damage and life payments (CR 119.8): every player by
 * default (Everybody Lives!), or {@link Subjects#you()} (Courageous Resolve). A resolution floats it on a player
 * ({@link GrantStaticEffectToPlayerEffect}), from whom {@code players} is judged; no permanent prints it, and only
 * floated copies are read ({@code GameQueryService.canPlayerLoseLife}).
 *
 * @param players who is restricted, judged as the restriction is checked
 */
public record PlayersCantLoseLifeEffect(PlayerSubject players) implements CardEffect {

    public PlayersCantLoseLifeEffect {
        if (!(players instanceof PlayerSubject.Each || players instanceof PlayerSubject.You)) {
            throw new IllegalArgumentException("Unsupported players for a static restriction: " + players);
        }
    }

    public PlayersCantLoseLifeEffect() {
        this(Subjects.eachPlayer());
    }
}
