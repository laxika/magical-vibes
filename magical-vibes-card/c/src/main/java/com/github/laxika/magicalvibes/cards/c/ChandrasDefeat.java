package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "HOU", collectorNumber = "86")
@CardRegistration(set = "AKR", collectorNumber = "147")
public class ChandrasDefeat extends Card {

    public ChandrasDefeat() {
        // Deals 5 damage to target red creature or red planeswalker.
        addSpellEffect(DealDamageEffect.toTargetCreatureOrPlaneswalker(5, new PermanentColorInPredicate(Set.of(CardColor.RED))));

        // If that permanent is a Chandra planeswalker, you may discard a card. If you do, draw a card.
        addSpellEffect(new ConditionalEffect(
                new TargetPermanentMatches(new PermanentAllOfPredicate(List.of(
                        new PermanentIsPlaneswalkerPredicate(),
                        new PermanentHasSubtypePredicate(CardSubtype.CHANDRA)))),
                UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null), new DrawCardEffect(1))));
    }
}
