package com.github.laxika.magicalvibes.model;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * The one source of everything random in a game: shuffles, coin flips, dice and picks at random. The same seed and the
 * same calls give the same results, so a game can be played again from its seed.
 *
 * <p>Each kind of random result has a method of its own, never a bare number generator, so a test can say what the next
 * coin flip, die roll or pick is.
 *
 * <p>Like the rest of the game it is used only while the {@link GameData} monitor is held. Whoever knows the seed or
 * the state knows every draw to come, so neither may reach a client, and ids, which clients see, aren't made from it.
 */
public class GameRandom {

    private static final SecureRandom SEEDS = new SecureRandom();
    /** SplitMix64's step: the state counts up by it, and each result is a mix of the state's bits. */
    private static final long STEP = 0x9E3779B97F4A7C15L;

    private final long seed;
    private long state;
    private final RandomGenerator generator = this::nextSeed;

    public GameRandom(long seed) {
        this.seed = seed;
        this.state = seed;
    }

    /** A source nobody can foresee. */
    public static GameRandom unpredictable() {
        return new GameRandom(SEEDS.nextLong());
    }

    /** The seed this source began with. */
    public long seed() {
        return seed;
    }

    /** A seed for another source, such as a subgame's, that follows from this one's. */
    public long nextSeed() {
        state += STEP;
        long mixed = state;
        mixed = (mixed ^ (mixed >>> 30)) * 0xBF58476D1CE4E5B9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94D049BB133111EBL;
        return mixed ^ (mixed >>> 31);
    }

    /** Flips a coin: whether it came up heads. */
    public boolean flipCoin() {
        return generator.nextBoolean();
    }

    /** Rolls one die: 1 to {@code sides}. */
    public int rollDie(int sides) {
        if (sides < 1) {
            throw new IllegalArgumentException("A die must have at least one side");
        }
        return generator.nextInt(sides) + 1;
    }

    /** A number from 0 to {@code bound} - 1. To choose among things, use {@link #pick}. */
    public int nextIndex(int bound) {
        return generator.nextInt(bound);
    }

    /** One of {@code candidates}, each as likely as the others. */
    public <T> T pick(List<T> candidates) {
        if (candidates.isEmpty()) {
            throw new IllegalArgumentException("Nothing to pick from");
        }
        return candidates.get(nextIndex(candidates.size()));
    }

    /** Up to {@code count} different ones of {@code candidates}, in the order they were picked. */
    public <T> List<T> pickSome(List<T> candidates, int count) {
        List<T> left = new ArrayList<>(candidates);
        List<T> picked = new ArrayList<>();
        while (picked.size() < count && !left.isEmpty()) {
            T next = pick(left);
            left.remove(next);
            picked.add(next);
        }
        return picked;
    }

    /** This source for {@code RandomDeckGenerator}, which draws from any generator; a game's rules use the methods above. */
    public RandomGenerator generator() {
        return generator;
    }

    /** Puts {@code list} in a random order. */
    public void shuffle(List<?> list) {
        Collections.shuffle(list, generator);
    }
}
