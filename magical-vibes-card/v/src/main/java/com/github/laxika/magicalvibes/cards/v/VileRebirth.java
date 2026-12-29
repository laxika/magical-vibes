package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "M13", collectorNumber = "115")
@CardRegistration(set = "M14", collectorNumber = "121")
public class VileRebirth extends Card {

    public VileRebirth() {
        addSpellEffect(ExileCardsEffect.cards(Subjects.targetCard(new CardTypePredicate(CardType.CREATURE),
                GraveyardSearchScope.ALL_GRAVEYARDS)));
        addSpellEffect(CreateTokenEffect.blackZombie(1));
    }
}
