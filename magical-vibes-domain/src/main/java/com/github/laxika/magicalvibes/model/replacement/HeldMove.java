package com.github.laxika.magicalvibes.model.replacement;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;

import java.util.List;
import java.util.UUID;

/**
 * A card that has left its zone and is in none while a player chooses which of its replacement effects apply
 * (CR 616.1). Nothing else happens until every held card has arrived.
 *
 * @param card      the card, or the one a permanent of several cards is known by
 * @param ownerId   whose zones it goes to
 * @param chooserId who chooses: its controller, or its owner when it has none
 * @param intended  the zone it was going to
 * @param outcomes  what can become of it
 * @param chosen    the outcome chosen, or {@code null} until then
 * @param departed  the permanent it was, or {@code null} when it didn't leave the battlefield
 */
public record HeldMove(Card card, UUID ownerId, UUID chooserId, Zone intended, List<MoveOutcome> outcomes,
                       MoveOutcome chosen, Departed departed) {

    /**
     * A permanent that has left the battlefield, for what is still to be done as its cards arrive.
     *
     * @param permanent               the permanent as it left
     * @param snapshot                its last-known information, for abilities that look back (CR 603.10a)
     * @param intended                where it was being put
     * @param effectMadeToken         whether only a continuous effect made it a token
     * @param deathTriggersSuppressed whether its death causes no triggers
     */
    public record Departed(Permanent permanent, DepartureSnapshot snapshot, Destination intended,
                           boolean effectMadeToken, boolean deathTriggersSuppressed) {
    }

    public HeldMove {
        outcomes = List.copyOf(outcomes);
    }

    /** A held card that wasn't a permanent. */
    public HeldMove(Card card, UUID ownerId, UUID chooserId, Zone intended, List<MoveOutcome> outcomes,
                    MoveOutcome chosen) {
        this(card, ownerId, chooserId, intended, outcomes, chosen, null);
    }

    /** Every card held: those that represented the permanent (CR 713.8d, 731.3d), or the one card. */
    public List<Card> cards() {
        return departed == null ? List.of(card) : departed.permanent().cardsLeavingBattlefield();
    }

    /** This move as its library is shuffled while it waits: the card goes among the others. */
    public HeldMove shuffled() {
        return new HeldMove(card, ownerId, chooserId, intended, outcomes.stream().map(outcome ->
                outcome.destination() instanceof Destination.Library
                        ? new MoveOutcome(outcome.key(), outcome.label(), Destination.libraryToShuffle(), outcome.riders())
                        : outcome).toList(), chosen, departed);
    }

    public HeldMove choosing(MoveOutcome outcome) {
        return new HeldMove(card, ownerId, chooserId, intended, outcomes, outcome, departed);
    }
}
