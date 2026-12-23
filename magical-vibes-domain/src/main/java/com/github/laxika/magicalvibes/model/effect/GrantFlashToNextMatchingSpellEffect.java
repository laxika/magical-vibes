package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;

/**
 * "The next [matching] spell you cast this turn can be cast as though it had flash": as it resolves, a floating effect
 * on the controller until a spell matching {@code predicate} is cast or the turn ends. "The next sorcery spell"
 * (Quicken) is a {@code CardTypePredicate}; "the next spell" (Ride the Avalanche) is {@link #nextSpell()}; "the next
 * spell of the chosen type" (Progenitor's Icon) is {@code CardHasSourceChosenSubtypePredicate(false)}, whose type is
 * written in as it resolves ({@code SubjectResolutionService.bindChosenValues}).
 *
 * @param playsLand "card you play" rather than "spell you cast": a land card too may be played as though it had flash,
 *                  though playing a land is never casting a spell (CR 305.1)
 */
public record GrantFlashToNextMatchingSpellEffect(CardPredicate predicate, boolean playsLand)
        implements NextMatchingSpellEffect {

    public GrantFlashToNextMatchingSpellEffect(CardPredicate predicate) {
        this(predicate, false);
    }

    /** "The next [matching] card you play this turn can be played as though it had flash" (Scout's Warning). */
    public static GrantFlashToNextMatchingSpellEffect nextCardPlayed(CardPredicate predicate) {
        return new GrantFlashToNextMatchingSpellEffect(predicate, true);
    }

    /** "The next spell you cast this turn can be cast as though it had flash." */
    public static GrantFlashToNextMatchingSpellEffect nextSpell() {
        return new GrantFlashToNextMatchingSpellEffect(new CardTruePredicate());
    }
}
