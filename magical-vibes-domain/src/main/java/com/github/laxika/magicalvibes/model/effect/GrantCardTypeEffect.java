package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;

/**
 * Static effect that grants a card type to permanents matching the given subject.
 * For equipment: "equipped creature is an artifact in addition to its other types" adds the type.
 * For auras: "enchanted creature is a [type]" similarly.
 *
 * @param cardType the card type to grant
 * <p>{@code cards} is the grant's reach past the battlefield: "the same is true for creature spells you control and
 * creature cards you own that aren't on the battlefield" (Biotransference), read by
 * {@code GameQueryService.cardHasType}.
 *
 * @param cardType the card type to grant
 * @param subject    which permanents are affected (EQUIPPED_CREATURE, ENCHANTED_CREATURE, etc.)
 * @param filter     optional predicate to restrict which permanents are affected
 * @param cards      the cards outside the battlefield and spells that also have the type; {@code null} for none
 */
public record GrantCardTypeEffect(CardType cardType, PermanentSubject subject, PermanentPredicate filter,
                                  CardSubject cards) implements TypeChangingEffect {

    public GrantCardTypeEffect(CardType cardType, PermanentSubject subject, PermanentPredicate filter) {
        this(cardType, subject, filter, null);
    }

    public GrantCardTypeEffect(CardType cardType, PermanentSubject subject) {
        this(cardType, subject, null);
    }

    /** "Becomes a[n] [card type] in addition to its other types", for the permanent a resolution floats it on. */
    public static GrantCardTypeEffect adds(CardType cardType) {
        return new GrantCardTypeEffect(Objects.requireNonNull(cardType, "cardType"), Subjects.target());
    }

    @Override
    public boolean changesItsPermanent() {
        return subject.equals(Subjects.target()) && filter == null && cards == null;
    }
}
