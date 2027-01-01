package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;

@CardRegistration(set = "STX", collectorNumber = "167")
public class BlotOutTheSky extends Card {

    public BlotOutTheSky() {
        addSpellEffect(
                CreateTokenEffect.creature("Inkling", 2, 1, List.of(CardColor.WHITE, CardColor.BLACK),
                        CardSubtype.INKLING)
                        .withAmount(new XValue()).withKeywords(Keyword.FLYING).tapped());

        var noncreatureNonland = new PermanentAllOfPredicate(List.of(
                new PermanentNotPredicate(new PermanentIsCreaturePredicate()),
                new PermanentNotPredicate(new PermanentIsLandPredicate())));
        addSpellEffect(new ConditionalEffect(
                Conditions.xAtLeast(6),
                DestroyTargetPermanentEffect.all(noncreatureNonland)));
    }
}
