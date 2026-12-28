package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.GameRandom;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Seeds the {@link GameRandom} of each new game. Without the property {@value #PROPERTY} nobody can foresee a seed. With
 * it, the first game a player asks for after the server started gets exactly that seed, so a game can be played again from the seed in the
 * server's log, and each later one a seed that follows from it.
 *
 * <p>The seed is never taken from or shown to a client: it tells every draw of the game.
 */
@Component
public class GameSeeds {

    static final String PROPERTY = "magicalvibes.game.seed";

    /** The next game's seed, or {@code null} if seeds are unpredictable. */
    private Long next;

    /** Reads the property from {@code environment}, as headless contexts resolve no {@code @Value}. */
    public GameSeeds(Environment environment) {
        this.next = environment.getProperty(PROPERTY, Long.class);
    }

    /** The random source of a new game. */
    public synchronized GameRandom newGameRandom() {
        if (next == null) {
            return GameRandom.unpredictable();
        }
        GameRandom random = new GameRandom(next);
        next = new GameRandom(next).nextSeed();
        return random;
    }
}
