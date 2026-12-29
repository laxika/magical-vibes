package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "DKA", collectorNumber = "26")
@CardRegistration(set = "DDQ", collectorNumber = "20")
public class ThrabenHeretic extends Card {

    public ThrabenHeretic() {
        // {T}: Exile target creature card from a graveyard.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(ExileCardsEffect.cards(Subjects.targetCard(new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.ALL_GRAVEYARDS))),
                "{T}: Exile target creature card from a graveyard."
        ));
    }
}
