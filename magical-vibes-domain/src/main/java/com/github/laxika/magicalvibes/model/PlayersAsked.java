package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The players a resolving effect asks one after another before anything happens (CR 101.4): who is still to be asked, in
 * turn order from the active player, and what the others answered. Kept by the entry as its progress and read by the
 * place of the effect that asks ({@link StackEntry#playersAsked}), so no effect of another resolution or a later step
 * finds it. While it is there, an answer resolves that effect again; the effect clears it once nobody is left to ask.
 *
 * @param effectIndex the place of the asking effect in the entry's effects to resolve
 * @param remaining   the players still to be asked, the one being asked first
 * @param answers     the answers so far, in the order given
 */
public record PlayersAsked(int effectIndex, List<UUID> remaining, List<Answer> answers) implements EntryProgress {

    /** What one player answered. */
    public sealed interface Answer {
        UUID playerId();
    }

    /**
     * The cards a player chose, in the order chosen, or none; they stay where they are until everyone has answered. For
     * a clash it is the revealed card if it goes to the bottom of their library.
     */
    public record Cards(UUID playerId, List<UUID> cardIds) implements Answer {
        public Cards {
            Objects.requireNonNull(playerId, "playerId");
            cardIds = List.copyOf(cardIds);
        }
    }

    /** The permanents a player chose; nothing happens to them until everyone has answered. */
    public record Permanents(UUID playerId, List<UUID> permanentIds) implements Answer {
        public Permanents {
            Objects.requireNonNull(playerId, "playerId");
            permanentIds = List.copyOf(permanentIds);
        }
    }

    /** The number a player chose, pays or bids. */
    public record Number(UUID playerId, int value) implements Answer {
        public Number {
            Objects.requireNonNull(playerId, "playerId");
        }
    }

    public PlayersAsked {
        remaining = List.copyOf(remaining);
        answers = List.copyOf(answers);
    }

    @Override
    public boolean goesOnWith(EntryProgress earlier) {
        return earlier instanceof PlayersAsked other && other.effectIndex == effectIndex;
    }

    /** Before anyone was asked. */
    public static PlayersAsked asking(int effectIndex, List<UUID> players) {
        return new PlayersAsked(effectIndex, players, List.of());
    }

    /** The player being asked, or {@code null} once nobody is left. */
    public UUID current() {
        return remaining.isEmpty() ? null : remaining.getFirst();
    }

    /** The player being asked gave {@code answer}: the next one is asked. */
    public PlayersAsked answered(Answer answer) {
        if (!answer.playerId().equals(current())) {
            throw new IllegalStateException("Not the player being asked: " + answer.playerId());
        }
        List<Answer> given = new ArrayList<>(answers);
        given.add(answer);
        return new PlayersAsked(effectIndex, remaining.subList(1, remaining.size()), given);
    }

    /** The player being asked has nothing to answer: the next one is asked. */
    public PlayersAsked skipped() {
        return new PlayersAsked(effectIndex, remaining.subList(1, remaining.size()), answers);
    }

    /** The last answer can't be carried out: its player is asked again, before the others. */
    public PlayersAsked again() {
        List<UUID> next = new ArrayList<>(remaining);
        next.addFirst(answers.getLast().playerId());
        return new PlayersAsked(effectIndex, next, answers.subList(0, answers.size() - 1));
    }

    /** The answers so far are carried out, for an effect that acts on each one at once: a later run finds none of them. */
    public PlayersAsked carriedOut() {
        return new PlayersAsked(effectIndex, remaining, List.of());
    }

    /** Only the questions to and answers of {@code players}: a player who left the game is asked no more. */
    public PlayersAsked among(Collection<UUID> players) {
        return players.containsAll(remaining)
                && answers.stream().allMatch(answer -> players.contains(answer.playerId())) ? this
                : new PlayersAsked(effectIndex, remaining.stream().filter(players::contains).toList(),
                        answers.stream().filter(answer -> players.contains(answer.playerId())).toList());
    }

    /** The answers of {@code kind}, in the order given. */
    public <T extends Answer> List<T> answers(Class<T> kind) {
        return answers.stream().filter(kind::isInstance).map(kind::cast).toList();
    }
}
