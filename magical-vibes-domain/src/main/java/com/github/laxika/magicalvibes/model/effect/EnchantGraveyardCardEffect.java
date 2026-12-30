package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * "Enchant creature card in a graveyard" (CR 702.5a): what the Aura spell targets and what the Aura can enchant as it
 * enters (Animate Dead). A spell effect that does nothing as the spell resolves; the Aura's own abilities say what
 * happens to the card it enchants.
 *
 * @param filter which cards in graveyards
 */
public record EnchantGraveyardCardEffect(CardPredicate filter) implements CardEffect {

    @Override
    public TargetSpec targetSpec() {
        return TargetSpec.benign(TargetPredicates.graveyardCards(filter, GraveyardSearchScope.ALL_GRAVEYARDS));
    }
}
