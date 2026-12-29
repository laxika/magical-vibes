package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "JUD", collectorNumber = "71")
@CardRegistration(set = "PHUK", collectorNumber = "44")
@CardRegistration(set = "PHUK", collectorNumber = "55")
public class RatsFeast extends Card {

    public RatsFeast() {
        addSpellEffect(ExileCardsEffect.cards(
                Subjects.targetGraveyardCards(null,
                        GraveyardSearchScope.ALL_GRAVEYARDS, new XValue()).exactly().fromASingleGraveyard()));
    }
}
