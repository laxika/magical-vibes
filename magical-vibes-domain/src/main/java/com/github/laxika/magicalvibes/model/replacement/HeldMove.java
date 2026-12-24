package com.github.laxika.magicalvibes.model.replacement;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.Zone;

import java.util.List;
import java.util.UUID;

/**
 * A card that has left its zone and is in none while a player chooses which of its replacement effects apply
 * (CR 616.1). Nothing else happens until every held card has arrived.
 *
 * @param card      the card
 * @param ownerId   whose zones it goes to
 * @param chooserId who chooses: its controller, or its owner when it has none
 * @param intended  the zone it was going to
 * @param outcomes  what can become of it
 * @param chosen    the outcome chosen, or {@code null} until then
 */
public record HeldMove(Card card, UUID ownerId, UUID chooserId, Zone intended, List<MoveOutcome> outcomes,
                       MoveOutcome chosen) {

    public HeldMove {
        outcomes = List.copyOf(outcomes);
    }

    /** This move as its library is shuffled while it waits: the card goes among the others. */
    public HeldMove shuffled() {
        return new HeldMove(card, ownerId, chooserId, intended, outcomes.stream().map(outcome ->
                outcome.destination() instanceof Destination.Library
                        ? new MoveOutcome(outcome.key(), outcome.label(), Destination.libraryToShuffle(), outcome.riders())
                        : outcome).toList(), chosen);
    }

    public HeldMove choosing(MoveOutcome outcome) {
        return new HeldMove(card, ownerId, chooserId, intended, outcomes, outcome);
    }
}
