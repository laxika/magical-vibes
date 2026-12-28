package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameRandom;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

/**
 * A game's random source whose next results a test has decided. Each kind of result is taken from its own queue, in the
 * order it was given; once that is empty the results are random again, from the seed.
 */
final class ScriptedGameRandom extends GameRandom {

    private final Deque<Boolean> flips = new ArrayDeque<>();
    private final Deque<Integer> rolls = new ArrayDeque<>();
    private final Deque<Object> picks = new ArrayDeque<>();
    private final List<Integer> diceRolled = new ArrayList<>();

    ScriptedGameRandom(long seed) {
        super(seed);
    }

    void addFlip(boolean heads) {
        flips.add(heads);
    }

    void addRoll(int result) {
        rolls.add(result);
    }

    void addPick(Object picked) {
        picks.add(picked);
    }

    @Override
    public boolean flipCoin() {
        return flips.isEmpty() ? super.flipCoin() : flips.remove();
    }

    @Override
    public int rollDie(int sides) {
        diceRolled.add(sides);
        if (rolls.isEmpty()) {
            return super.rollDie(sides);
        }
        int result = rolls.remove();
        if (result < 1 || result > sides) {
            throw new AssertionError("A die with " + sides + " sides was rolled, which can't be the forced " + result);
        }
        return result;
    }

    @Override
    public <T> T pick(List<T> candidates) {
        if (picks.isEmpty()) {
            return super.pick(candidates);
        }
        Object wanted = picks.remove();
        return candidates.stream().filter(candidate -> isSame(candidate, wanted)).findFirst()
                .orElseThrow(() -> new AssertionError("The forced pick " + wanted + " is not among " + candidates));
    }

    private static boolean isSame(Object candidate, Object wanted) {
        return candidate.equals(wanted) || idOf(candidate) != null && idOf(candidate).equals(idOf(wanted));
    }

    private static UUID idOf(Object object) {
        return switch (object) {
            case UUID id -> id;
            case Card card -> card.getId();
            case ExiledCardEntry exiled -> exiled.card().getId();
            case Permanent permanent -> permanent.getId();
            case Player player -> player.getId();
            default -> null;
        };
    }

    /** The number of sides of each die rolled so far, forced or not. */
    List<Integer> diceRolled() {
        return List.copyOf(diceRolled);
    }

    /** The results that were decided but never asked for, or an empty string. */
    String unused() {
        StringBuilder unused = new StringBuilder();
        if (!flips.isEmpty()) unused.append(" coin flips (heads?) ").append(flips);
        if (!rolls.isEmpty()) unused.append(" die rolls ").append(rolls);
        if (!picks.isEmpty()) unused.append(" picks ").append(picks);
        return unused.toString();
    }
}
