package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import java.util.List;

/**
 * "Discover N" (CR 701.57a): exile cards from the top of your library until you exile a nonland card with mana value N or
 * less. You may cast that card without paying its mana cost if the resulting spell's mana value is N or less. If you
 * don't cast it, put it into your hand. Put the remaining exiled cards on the bottom of your library in a random order.
 * It resolves as the {@link #exile} and the {@link #stepsAfterTheExile}. A following effect reads the discovered card's
 * mana value as {@code EventValue}: N when no card was discovered (Hit the Mother Lode).
 */
public record DiscoverEffect(DynamicAmount discoverValue) implements CardEffect {

    public DiscoverEffect(int discoverValue) {
        this(new Fixed(discoverValue));
    }

    /** "Exile cards from the top of your library until you exile a nonland card with mana value {@code n} or less." */
    public static ExileCardsFromTopUntilEffect exile(int n) {
        return new ExileCardsFromTopUntilEffect(Subjects.you(), discoverable(n));
    }

    /** The cast, the hand, the rest and, with all of it done, the player having discovered (CR 701.57b). */
    public static List<CardEffect> stepsAfterTheExile(int n) {
        CardSubject discovered = Subjects.cardsThisWay(StepKind.EXILE, discoverable(n));
        return List.of(
                CastCardsWithoutPayingManaCostEffect.upTo(1, discovered)
                        .eachWithManaValueAtMost(new Fixed(n))
                        .askedInSearchWindow("Discover " + n
                                + " — cast {card} without paying its mana cost or put it into your hand."),
                new PutCardsIntoHandEffect(discovered),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.cardsThisWay(StepKind.EXILE)),
                new HasDiscovered(n));
    }

    private static CardPredicate discoverable(int n) {
        return new CardAllOfPredicate(List.of(ExileCardsFromTopUntilEffect.NONLAND, new CardMaxManaValuePredicate(n)));
    }

    /** Engine-built, the last part of discover {@code n}: "whenever you discover" abilities trigger. */
    public record HasDiscovered(int n) implements CardEffect {
    }
}
