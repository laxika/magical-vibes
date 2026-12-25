package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.ArrayList;
import java.util.List;

/**
 * Protection from a quality of permanents: "protection from snow", "from legendary creatures", "from non-Spirit
 * creatures" ({@code PermanentAllOfPredicate(creature, PermanentNotPredicate(PermanentHasSubtypePredicate(SPIRIT)))};
 * a changeling has every creature type, so it is a Spirit), "from Ring-bearers" ({@code PermanentIsRingBearerPredicate},
 * judged as the protection is checked, so it follows the Ring-bearer designation). A source on the battlefield is judged
 * by {@link #predicate()} as it is now.
 *
 * <p>A quality made only of card types, subtypes and supertypes also covers the sources that aren't on the battlefield
 * and are of that type (CR 702.16a): a spell, and the card an ability comes from in a hand or graveyard, each judged as
 * it is now ({@link #offBattlefieldQuality()}). Any other quality (counters, a designation) is a quality of permanents
 * only.
 *
 * @param predicate     the quality
 * @param opponentsOnly "protection from creatures your opponents control" (Crypsis): only the sources the opponents of
 *                      this permanent's controller control, judged as the protection is checked; a source with no
 *                      controller (a card in a graveyard) counts as its owner's
 */
public record ProtectionFromPermanentsMatchingEffect(PermanentPredicate predicate, boolean opponentsOnly)
        implements CardEffect {

    public ProtectionFromPermanentsMatchingEffect(PermanentPredicate predicate) {
        this(predicate, false);
    }

    /**
     * The quality as it judges a source that isn't on the battlefield: {@link #predicate()} as a card predicate when it
     * reads only card types, subtypes and supertypes (and their negations and combinations); {@code null} otherwise,
     * when the protection covers permanents only.
     */
    public CardPredicate offBattlefieldQuality() {
        return asCardTypeQuality(predicate);
    }

    private static CardPredicate asCardTypeQuality(PermanentPredicate predicate) {
        return switch (predicate) {
            case PermanentIsCreaturePredicate ignored -> new CardTypePredicate(CardType.CREATURE);
            case PermanentIsArtifactPredicate ignored -> new CardTypePredicate(CardType.ARTIFACT);
            case PermanentIsEnchantmentPredicate ignored -> new CardTypePredicate(CardType.ENCHANTMENT);
            case PermanentIsLandPredicate ignored -> new CardTypePredicate(CardType.LAND);
            case PermanentHasCardTypePredicate p -> new CardTypePredicate(p.cardType());
            case PermanentHasSubtypePredicate p -> new CardSubtypePredicate(p.subtype());
            case PermanentHasSupertypePredicate p -> new CardSupertypePredicate(p.supertype());
            case PermanentNotPredicate p -> {
                CardPredicate inner = asCardTypeQuality(p.predicate());
                yield inner == null ? null : new CardNotPredicate(inner);
            }
            case PermanentAllOfPredicate p -> {
                List<CardPredicate> parts = asCardTypeQualities(p.predicates());
                yield parts == null ? null : new CardAllOfPredicate(parts);
            }
            case PermanentAnyOfPredicate p -> {
                List<CardPredicate> parts = asCardTypeQualities(p.predicates());
                yield parts == null ? null : new CardAnyOfPredicate(parts);
            }
            default -> null;
        };
    }

    private static List<CardPredicate> asCardTypeQualities(List<PermanentPredicate> predicates) {
        List<CardPredicate> parts = new ArrayList<>(predicates.size());
        for (PermanentPredicate part : predicates) {
            CardPredicate card = asCardTypeQuality(part);
            if (card == null) {
                return null;
            }
            parts.add(card);
        }
        return List.copyOf(parts);
    }
}
