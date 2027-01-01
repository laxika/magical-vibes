package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "BOK", collectorNumber = "18")
@CardRegistration(set = "VOC", collectorNumber = "95")
public class OyobiWhoSplitTheHeavens extends Card {

    public OyobiWhoSplitTheHeavens() {
        // Whenever you cast a Spirit or Arcane spell, create a 3/3 white Spirit creature token
        // with flying.
        addTrigger(Triggers.youCastSpell()
                        .withFilter(new CardAnyOfPredicate(List.of(
                                new CardSubtypePredicate(CardSubtype.SPIRIT),
                                new CardSubtypePredicate(CardSubtype.ARCANE)))),
                CreateTokenEffect.creature("Spirit", 3, 3, CardColor.WHITE, CardSubtype.SPIRIT)
                        .withKeywords(Keyword.FLYING));
    }
}
