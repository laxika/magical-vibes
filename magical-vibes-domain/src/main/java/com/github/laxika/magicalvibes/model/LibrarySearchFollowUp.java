package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import lombok.With;

import java.util.List;
import java.util.UUID;

/**
 * Carry-over work attached to a {@link PendingInteraction.LibrarySearch} (via {@link LibrarySearchParams#followUp()})
 * and performed when its choice completes: {@code opponentExileChoice} prompts the opponent after the Distant Memories
 * exile; {@code imprintSourcePermanentId} receives the imprinted card when the face-down exile completes;
 * {@code secondBoundedPick} begins the next bounded pick (may reveal a card of its type or subtype from the same
 * looked-at cards to hand, then dispose the rest) after the prior pick resolves (Gift of the Gargantuan, Benefaction of
 * Rhonas, Kaalia, Zenith Seeker); {@code selectedCardFollowUp} is an effect about the card chosen from a look.
 */
@With
public record LibrarySearchFollowUp(PendingOpponentExileChoice opponentExileChoice,
                                    UUID imprintSourcePermanentId,
                                    SecondBoundedPick secondBoundedPick,
                                    SelectedCardFollowUp selectedCardFollowUp) {

    public record SelectedCardFollowUp(CardPredicate predicate, CardEffect effect) {
    }

    /**
     * State for the second of two bounded picks: the card {@code type}, {@code subtype}, or custom
     * {@code predicate} still to be offered and where the unchosen looked-at cards go once it
     * resolves ({@code restToGraveyard} true = graveyard, false = bottom of the library).
     */
    public record SecondBoundedPick(CardType type, boolean restToGraveyard, CardSubtype subtype,
                                    List<CardSubtype> remainingSubtypes, boolean randomRest,
                                    LibrarySearchDestination destination,
                                    CardPredicate predicate,
                                    String prompt,
                                    List<PredicatePick> remainingPredicatePicks) {

        public record PredicatePick(CardPredicate predicate, String prompt) {
        }

        public SecondBoundedPick(CardType type, boolean restToGraveyard, CardSubtype subtype,
                                 List<CardSubtype> remainingSubtypes, boolean randomRest,
                                 LibrarySearchDestination destination) {
            this(type, restToGraveyard, subtype, remainingSubtypes, randomRest, destination, null, null, List.of());
        }

        public SecondBoundedPick {
            remainingSubtypes = List.copyOf(remainingSubtypes);
            remainingPredicatePicks = List.copyOf(remainingPredicatePicks);
        }

        public static SecondBoundedPick subtype(CardSubtype subtype, List<CardSubtype> remaining,
                                                boolean randomRest, LibrarySearchDestination destination) {
            return new SecondBoundedPick(null, false, subtype, remaining, randomRest, destination);
        }

        public static SecondBoundedPick terminal(boolean randomRest) {
            return terminal(randomRest, LibrarySearchDestination.HAND);
        }

        public static SecondBoundedPick terminal(boolean randomRest, LibrarySearchDestination destination) {
            return new SecondBoundedPick(null, false, null, List.of(), randomRest, destination);
        }

        public static SecondBoundedPick predicate(CardPredicate predicate, String prompt,
                                                  boolean randomRest,
                                                  LibrarySearchDestination destination) {
            return predicate(predicate, prompt, randomRest, destination, List.of());
        }

        public static SecondBoundedPick predicate(CardPredicate predicate, String prompt,
                                                  boolean randomRest,
                                                  LibrarySearchDestination destination,
                                                  List<PredicatePick> remainingPredicatePicks) {
            return new SecondBoundedPick(null, false, null, List.of(), randomRest, destination, predicate, prompt,
                    remainingPredicatePicks);
        }
    }

    public static final LibrarySearchFollowUp NONE = new LibrarySearchFollowUp(null, null, null, null);

    public static LibrarySearchFollowUp forSelectedCard(CardPredicate predicate, CardEffect effect) {
        return NONE.withSelectedCardFollowUp(new SelectedCardFollowUp(predicate, effect));
    }

    /** Runs a selected-card follow-up before putting the unchosen bounded-pick cards back randomly. */
    public static LibrarySearchFollowUp forSelectedCardWithRandomRest(
            CardPredicate predicate, CardEffect effect) {
        return forSelectedCard(predicate, effect).withSecondBoundedPick(SecondBoundedPick.terminal(true));
    }

    public static LibrarySearchFollowUp forSecondBoundedPick(CardType type, boolean restToGraveyard,
                                                              LibrarySearchDestination destination) {
        return forSecondBoundedPick(type, restToGraveyard, false, destination);
    }

    public static LibrarySearchFollowUp forSecondBoundedPick(CardPredicate predicate, String prompt,
                                                              boolean randomRest,
                                                              LibrarySearchDestination destination) {
        return forBoundedPick(SecondBoundedPick.predicate(
                predicate, prompt, randomRest, destination));
    }

    public static LibrarySearchFollowUp forSecondBoundedPick(CardType type, boolean restToGraveyard,
                                                              boolean randomRest,
                                                              LibrarySearchDestination destination) {
        return forBoundedPick(
                new SecondBoundedPick(type, restToGraveyard, null, List.of(), randomRest, destination));
    }

    /** Begins a bounded subtype-pick flow, optionally randomizing the cards left on the bottom. */
    public static LibrarySearchFollowUp forSubtypeBoundedPick(List<CardSubtype> subtypes,
                                                               boolean randomRest) {
        return forSubtypeBoundedPick(subtypes, randomRest, LibrarySearchDestination.HAND);
    }

    /** Begins a bounded subtype-pick flow with the chosen-card destination preserved. */
    public static LibrarySearchFollowUp forSubtypeBoundedPick(List<CardSubtype> subtypes,
                                                               boolean randomRest,
                                                               LibrarySearchDestination destination) {
        if (subtypes.isEmpty()) {
            return forBoundedPick(SecondBoundedPick.terminal(randomRest, destination));
        }
        return forBoundedPick(SecondBoundedPick.subtype(
                subtypes.getFirst(), subtypes.subList(1, subtypes.size()), randomRest, destination));
    }

    public static LibrarySearchFollowUp forBoundedPick(SecondBoundedPick pick) {
        return NONE.withSecondBoundedPick(pick);
    }

    public static LibrarySearchFollowUp opponentExile(PendingOpponentExileChoice choice) {
        return NONE.withOpponentExileChoice(choice);
    }

    public static LibrarySearchFollowUp imprint(UUID sourcePermanentId) {
        return NONE.withImprintSourcePermanentId(sourcePermanentId);
    }
}
