package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;


@CardRegistration(set = "RNA", collectorNumber = "104")
@CardRegistration(set = "ANB", collectorNumber = "71")
public class GoblinGathering extends Card {

    public GoblinGathering() {
        CardsInGraveyard namedCardsInGraveyard = new CardsInGraveyard(
                new CardNamedPredicate("Goblin Gathering"), CountScope.CONTROLLER);
        addSpellEffect(CreateTokenEffect.creature("Goblin", 1, 1, CardColor.RED, CardSubtype.GOBLIN)
                .withAmount(new Sum(new Fixed(2), namedCardsInGraveyard)));
    }
}
