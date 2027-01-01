package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;

import java.util.List;

@CardRegistration(set = "CSP", collectorNumber = "123")
public class SoundTheCall extends Card {

    public SoundTheCall() {
        CardsInGraveyard sameNameCards = new CardsInGraveyard(
                new CardNamedPredicate("Sound the Call"), CountScope.ANY_PLAYER);
        addSpellEffect(CreateTokenEffect.creature("Wolf", 1, 1, CardColor.GREEN, CardSubtype.WOLF)
                .withAbilities(List.of(StaticAbility.of(BoostEffect.self(sameNameCards, sameNameCards)))));
    }
}
