package com.github.laxika.magicalvibes.model.replacement;

import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;

import java.util.List;
import java.util.Objects;

/**
 * Where a card or permanent ends up once every replacement effect that applies to its {@link ZoneMoveEvent} has been
 * applied in one of the orders CR 616.1 allows, and what else happens then. When a move has several, its chooser picks
 * one. Plain data, so an answer can wait in the game for the move it is about.
 *
 * @param key         its answer key, its position among the outcomes offered
 * @param label       what the choosing player reads; a face-down source is named only to a player who may look at it
 *                    (CR 708.5, 708.6)
 * @param destination where it goes
 * @param riders      what else the replacements do
 */
public record MoveOutcome(String key, GameText label, Destination destination, List<MoveRider> riders) {

    public MoveOutcome {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(destination, "destination");
        riders = List.copyOf(riders);
    }

    /** Whether {@code other} does the same thing, however it is offered. */
    public boolean sameAs(MoveOutcome other) {
        return destination.equals(other.destination) && riders.equals(other.riders);
    }

    /** Its option in the replacement prompt. */
    public ChoiceOption option() {
        return new ChoiceOption(key, label);
    }

    public <R extends MoveRider> List<R> riders(Class<R> type) {
        return riders.stream().filter(type::isInstance).map(type::cast).toList();
    }
}
