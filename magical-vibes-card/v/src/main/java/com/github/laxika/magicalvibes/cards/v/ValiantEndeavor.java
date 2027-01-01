package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.RollTwoDiceChooseOneEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentStatAmountPredicate;

import java.util.List;

@CardRegistration(set = "AFC", collectorNumber = "13")
public class ValiantEndeavor extends Card {

    public ValiantEndeavor() {
        addSpellEffect(new RollTwoDiceChooseOneEffect(6));
        addSpellEffect(DestroyTargetPermanentEffect.all(new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                PermanentStatAmountPredicate.atLeast(PermanentStatAmountPredicate.Stat.POWER, new XValue())))));
        addSpellEffect(CreateTokenEffect.creature("Knight", 2, 2, CardColor.WHITE, CardSubtype.KNIGHT)
                .withAmount(new EventValue()).withKeywords(Keyword.VIGILANCE));
    }
}
