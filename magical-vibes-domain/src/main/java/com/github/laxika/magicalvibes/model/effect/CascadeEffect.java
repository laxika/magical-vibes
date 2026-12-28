package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import java.util.List;

/**
 * Cascade (CR 702.85a), "when you cast this spell, exile cards from the top of your library until you exile a nonland
 * card whose mana value is less than this spell's mana value. You may cast that card without paying its mana cost if the
 * resulting spell's mana value is less than this spell's mana value. Then put all cards exiled this way that weren't cast
 * on the bottom of your library in a random order." It resolves as its {@link #steps}.
 *
 * <p>Printed on a card it is the effect of {@code Triggers.youCastThisSpell()}; "the next spell you cast has cascade" and
 * "[spells] you cast have cascade" put it on a trigger for that spell, whose mana value counts then. An ability that
 * exiles until a card of its own kind is written as such steps on the card (Jodah, the Unifier; Codie, Vociferous Codex).
 */
public record CascadeEffect() implements CardEffect {

    /** The exile, the cast and the rest, for a spell whose mana value is {@code manaValue}. */
    public static List<CardEffect> steps(int manaValue) {
        var lesserNonland = new CardAllOfPredicate(List.of(ExileCardsFromTopUntilEffect.NONLAND,
                new CardMaxManaValuePredicate(manaValue - 1)));
        return List.of(
                new ExileCardsFromTopUntilEffect(Subjects.you(), lesserNonland),
                CastCardsWithoutPayingManaCostEffect.upTo(1, Subjects.cardsThisWay(StepKind.EXILE, lesserNonland))
                        .eachWithManaValueAtMost(new Fixed(manaValue - 1))
                        .askedInSearchWindow("Cascade — you may cast {card} without paying its mana cost."),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.cardsThisWay(StepKind.EXILE)));
    }
}
