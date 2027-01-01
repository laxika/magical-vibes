package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "EVE", collectorNumber = "82")
@CardRegistration(set = "GTC", collectorNumber = "212")
@CardRegistration(set = "UMA", collectorNumber = "211")
public class BeckonApparition extends Card {

    public BeckonApparition() {
        addSpellEffect(ExileCardsEffect.cards(Subjects.targetCard(null, GraveyardSearchScope.ALL_GRAVEYARDS)));
        addSpellEffect(
                CreateTokenEffect.creature("Spirit", 1, 1, List.of(CardColor.WHITE, CardColor.BLACK),
                        CardSubtype.SPIRIT)
                        .withKeywords(Keyword.FLYING));
    }
}
