package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;

import java.util.List;
import java.util.Set;

/**
 * Records card types, supertypes, subtypes, and activated abilities that follow the source's card identity between
 * zones. A grant
 * to a drafted or chosen card is {@link #to} over {@code Subjects.cardsThisWay(StepKind.CONJURE)} or
 * {@code cardsThisWay(StepKind.CHOOSE)}.
 *
 * <p>When {@code replacesCreatureTypes} is set the granted subtypes are the card's new creature types,
 * replacing the ones it had ("perpetually becomes a Dragon"); otherwise they are added to the existing
 * subtypes ("in addition to its other types").
 *
 * <p>{@code cards} names other cards than the source's ("it perpetually becomes an artifact" after an exile step,
 * "target creature perpetually becomes a Goat" over {@code Subjects.cardsOf(Subjects.target())});
 * without it the grant is to the ability's own object, as {@code Subjects.sourceObjectCard()} names it (CR 400.7).
 *
 * <p>{@code supertypes} are added to the card's supertypes ("perpetually becomes a basic Island in addition to its
 * other types": {@link #withSupertypes}); a copy of the card copies its printed ones, as the change is made to the
 * card, not to its copiable values (CR 707.2).
 */
public record PerpetuallyGrantCardCharacteristicsEffect(
        Set<CardType> cardTypes,
        Set<CardSubtype> subtypes,
        List<ActivatedAbility> activatedAbilities,
        boolean replacesCreatureTypes,
        CardSubject cards,
        Set<CardSupertype> supertypes
) implements CardEffect {

    public PerpetuallyGrantCardCharacteristicsEffect(Set<CardType> cardTypes, Set<CardSubtype> subtypes,
                                                     List<ActivatedAbility> activatedAbilities,
                                                     boolean replacesCreatureTypes, CardSubject cards) {
        this(cardTypes, subtypes, activatedAbilities, replacesCreatureTypes, cards, Set.of());
    }

    public PerpetuallyGrantCardCharacteristicsEffect(Set<CardType> cardTypes, Set<CardSubtype> subtypes,
                                                     List<ActivatedAbility> activatedAbilities,
                                                     boolean replacesCreatureTypes) {
        this(cardTypes, subtypes, activatedAbilities, replacesCreatureTypes, null);
    }

    /** This grant to the cards {@code cards} names. */
    public PerpetuallyGrantCardCharacteristicsEffect to(CardSubject cards) {
        return new PerpetuallyGrantCardCharacteristicsEffect(
                cardTypes, subtypes, activatedAbilities, replacesCreatureTypes, cards, supertypes);
    }

    /** This grant adding the supertypes {@code supertypes} too ("perpetually becomes a basic Island"). */
    public PerpetuallyGrantCardCharacteristicsEffect withSupertypes(Set<CardSupertype> supertypes) {
        return new PerpetuallyGrantCardCharacteristicsEffect(
                cardTypes, subtypes, activatedAbilities, replacesCreatureTypes, cards, supertypes);
    }

    public PerpetuallyGrantCardCharacteristicsEffect {
        cardTypes = Set.copyOf(cardTypes);
        subtypes = Set.copyOf(subtypes);
        supertypes = Set.copyOf(supertypes);
        activatedAbilities = List.copyOf(activatedAbilities);
    }

    public PerpetuallyGrantCardCharacteristicsEffect(Set<CardType> cardTypes, Set<CardSubtype> subtypes,
                                                       List<ActivatedAbility> activatedAbilities) {
        this(cardTypes, subtypes, activatedAbilities, false);
    }

    /**
     * The target its cards subject declares: "another target non-Goat creature perpetually becomes a Goat" is
     * {@code to(Subjects.cardsOf(Subjects.target()))} (The Grand Goatnapper); nothing otherwise.
     */
    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        return CardSubject.graveyardTargetsOf(cards);
    }

    @Override
    public TargetSpec targetSpec() {
        return cards == null ? TargetSpec.NONE : cards.targetSpec();
    }

    /** The card perpetually becomes the given creature types, replacing the creature types it had. */
    public static PerpetuallyGrantCardCharacteristicsEffect becomingCreatureTypes(Set<CardSubtype> creatureTypes) {
        return new PerpetuallyGrantCardCharacteristicsEffect(Set.of(), creatureTypes, List.of(), true);
    }
}
