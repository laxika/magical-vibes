package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;

/**
 * "Exile other target creatures from the battlefield and/or creature cards from graveyards. When this creature leaves
 * the battlefield, return the exiled cards to their owners' hands" (Angel of Serenity). The card's target group says
 * how many of them.
 *
 * <p>Each exiled card is registered as a pending return keyed on the source permanent. Tokens exiled this way cease to
 * exist (CR 111.7) and register no return.
 *
 * @param returnToHand         whether the cards return to their owners' hands rather than to the battlefield
 * @param optionalAtResolution "you may exile": the controller may decline as the ability resolves, after choosing
 *                             targets
 */
public record ExileTargetCreaturesUntilSourceLeavesEffect(boolean returnToHand, boolean optionalAtResolution)
        implements CardEffect {

    private static final TargetSpec OTHER_CREATURE_OR_CREATURE_CARD = TargetSpec.harmful(TargetPredicates.anyOf(
            TargetPredicates.permanents(new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                    new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())))),
            TargetPredicates.graveyardCards(new CardTypePredicate(CardType.CREATURE),
                    GraveyardSearchScope.ALL_GRAVEYARDS)));

    @Override
    public TargetSpec targetSpec() {
        return OTHER_CREATURE_OR_CREATURE_CARD;
    }
}
