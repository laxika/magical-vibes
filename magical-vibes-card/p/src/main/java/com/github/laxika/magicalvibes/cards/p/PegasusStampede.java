package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.BuybackPaid;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;


@CardRegistration(set = "EXO", collectorNumber = "14")
@CardRegistration(set = "TPR", collectorNumber = "24")
@CardRegistration(set = "ATH", collectorNumber = "12")
public class PegasusStampede extends Card {

    public PegasusStampede() {
        addStaticEffect(new BuybackEffect(new PermanentIsLandPredicate(), "a land"));
        addSpellEffect(CreateTokenEffect.creature("Pegasus", 1, 1, CardColor.WHITE, CardSubtype.PEGASUS)
                .withKeywords(Keyword.FLYING));
        addSpellEffect(new ConditionalEffect(new BuybackPaid(), ReturnToHandEffect.selfSpell()));
    }
}
