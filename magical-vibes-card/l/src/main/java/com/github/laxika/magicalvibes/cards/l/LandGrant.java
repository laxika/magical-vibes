package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.RevealCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.MatchingCardsInHand;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "MMQ", collectorNumber = "255")
public class LandGrant extends Card {

    public LandGrant() {
        addCastingOption(new AlternateHandCast(
                List.of(RevealCardsFromHandCastingCost.entireHand()),
                AmountComparison.atMost(new MatchingCardsInHand(CountScope.CONTROLLER, new CardTypePredicate(CardType.LAND)), 0),
                false));
        addSpellEffect(new SearchLibraryEffect(
                new CardSubtypePredicate(CardSubtype.FOREST)));
    }
}
