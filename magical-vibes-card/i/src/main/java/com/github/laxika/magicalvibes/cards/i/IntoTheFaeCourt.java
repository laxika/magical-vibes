package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CanBlockOnlyIfAttackerMatchesPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "57")
public class IntoTheFaeCourt extends Card {

    public IntoTheFaeCourt() {
        addSpellEffect(new DrawCardEffect(3));
        addSpellEffect(CreateTokenEffect.creature("Faerie", 1, 1, CardColor.BLUE, CardSubtype.FAERIE)
                .withKeywords(Keyword.FLYING)
                .withAbilities(List.of(
                        StaticAbility.of(new CanBlockOnlyIfAttackerMatchesPredicateEffect(
                        new PermanentHasKeywordPredicate(Keyword.FLYING),
                        "creatures with flying"
                )))));
    }
}
