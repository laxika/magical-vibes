package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "IKO", collectorNumber = "67")
@CardRegistration(set = "SLC", collectorNumber = "2020")
@CardRegistration(set = "DSC", collectorNumber = "127")
@CardRegistration(set = "OTC", collectorNumber = "113")
public class SharkTyphoon extends Card {

    public SharkTyphoon() {
        CreateTokenEffect castShark =
                CreateTokenEffect.creature("Shark", new TargetSpellManaValue(), CardColor.BLUE, CardSubtype.SHARK)
                        .withKeywords(Keyword.FLYING);
        addTrigger(Triggers.youCastSpell().withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))),
                castShark);

        CreateTokenEffect cyclingShark =
                CreateTokenEffect.creature("Shark", new XValue(), CardColor.BLUE, CardSubtype.SHARK)
                        .withKeywords(Keyword.FLYING);
        addTrigger(Triggers.youCycleThisCard(), cyclingShark);
        addCycling("{X}{1}{U}");
    }
}
