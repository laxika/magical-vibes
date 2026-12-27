package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.UUID;

/**
 * The cards a player is asked to choose from a list as an effect resolves ("choose a creature card in your graveyard",
 * "collect evidence 6", CR 608.2d), before that effect changes anything. Kept by the entry as its progress and read by
 * the place of the effect that asks ({@link StackEntry#cardPicks}); the answer resolves that effect again, which takes
 * it and may ask its next choice.
 *
 * @param effectIndex the place of the asking effect in the entry's effects to resolve
 * @param choice      which of the effect's choices is asked, 0 for the first ("one of each" makes several)
 * @param picked      what the choices before this one chose
 * @param answer      the cards chosen, empty for none, or {@code null} while the question is open
 */
public record CardPicks(int effectIndex, int choice, List<UUID> picked, List<UUID> answer) implements EntryProgress {

    public CardPicks {
        picked = List.copyOf(picked);
        answer = answer == null ? null : List.copyOf(answer);
    }

    /** The first or only choice of the effect at {@code effectIndex}. */
    public static CardPicks asking(int effectIndex) {
        return asking(effectIndex, 0, List.of());
    }

    /** The effect's choice number {@code choice}, those before it having chosen {@code picked}. */
    public static CardPicks asking(int effectIndex, int choice, List<UUID> picked) {
        return new CardPicks(effectIndex, choice, picked, null);
    }

    @Override
    public boolean goesOnWith(EntryProgress earlier) {
        return earlier instanceof CardPicks other && other.effectIndex == effectIndex;
    }

    /** Whether the player hasn't chosen yet. */
    public boolean open() {
        return answer == null;
    }

    public CardPicks answered(List<UUID> cardIds) {
        if (!open()) {
            throw new IllegalStateException("No card is being chosen");
        }
        return new CardPicks(effectIndex, choice, picked, cardIds);
    }
}
