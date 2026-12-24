package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import java.util.List;

@CardRegistration(set = "CSP", collectorNumber = "73")
public class TresserhornSkyknight extends Card {

    public TresserhornSkyknight() {
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.source()).from(new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(), new PermanentHasKeywordPredicate(Keyword.FIRST_STRIKE)))));
    }
}
