package com.github.laxika.magicalvibes.model.effect;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * "Look at the top N cards of your library. Put one of them into your hand, one [on top of your library | into your
 * graveyard | on the bottom of your library], and [one on the bottom | exile one of them]": looks at as many cards as
 * {@code destinations} names and puts one of them into each destination, the controller choosing which card goes where
 * in one prompt ({@code PendingInteraction.LookedAtCardsDistribution}). With fewer cards in the library, the first
 * destinations in order take them (the Telling Time, Moment of Truth and Expressive Iteration rulings: follow the
 * instructions in the order given); a single card goes to the first destination unasked.
 *
 * <p>Each destination takes one card and is named once: {@code HAND}, {@code TOP_OF_LIBRARY},
 * {@code BOTTOM_OF_LIBRARY}, {@code GRAVEYARD} (a zone change, not a mill) or {@code EXILE}. With an {@code EXILE}
 * destination the effect is the resolution's {@code StepKind.EXILE} step, begun as nothing and recorded as the choice
 * is answered, so "you may play the exiled card this turn" is a following
 * {@code AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.EXILE))} (Expressive Iteration).
 *
 * @param destinations where the looked-at cards go, one card each, in the order the card's text gives them
 */
public record LookAtTopCardsDistributeEffect(List<LookDestination> destinations) implements CardEffect {

    private static final Set<LookDestination> ONE_CARD_DESTINATIONS = EnumSet.of(LookDestination.HAND,
            LookDestination.TOP_OF_LIBRARY, LookDestination.BOTTOM_OF_LIBRARY, LookDestination.GRAVEYARD,
            LookDestination.EXILE);

    public LookAtTopCardsDistributeEffect {
        destinations = List.copyOf(destinations);
        if (destinations.size() < 2) {
            throw new IllegalArgumentException("A distribution needs at least two destinations");
        }
        if (Set.copyOf(destinations).size() != destinations.size()) {
            throw new IllegalArgumentException("Each destination takes one card: " + destinations);
        }
        if (!ONE_CARD_DESTINATIONS.containsAll(destinations)) {
            throw new IllegalArgumentException("Unsupported distribution destination in " + destinations);
        }
    }

    /** Looks at one card for each destination and puts one into each, in the order given. */
    public static LookAtTopCardsDistributeEffect oneEach(LookDestination... destinations) {
        return new LookAtTopCardsDistributeEffect(List.of(destinations));
    }

    /** How many cards are looked at: one for each destination. */
    public int lookCount() {
        return destinations.size();
    }
}
