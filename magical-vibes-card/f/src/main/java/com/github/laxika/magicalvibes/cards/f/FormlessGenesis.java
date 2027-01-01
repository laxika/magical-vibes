package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Retrace;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.CardType;


@CardRegistration(set = "DSC", collectorNumber = "34")
@CardRegistration(set = "DSC", collectorNumber = "61")
@CardRegistration(set = "EOC", collectorNumber = "96")
public class FormlessGenesis extends Card {

    public FormlessGenesis() {
        CardsInGraveyard landCardsInGraveyard = new CardsInGraveyard(
                new CardTypePredicate(CardType.LAND), CountScope.CONTROLLER);
        addSpellEffect(
                CreateTokenEffect.colorlessCreature("Shapeshifter", landCardsInGraveyard, CardSubtype.SHAPESHIFTER)
                        .withKeywords(Keyword.CHANGELING, Keyword.DEATHTOUCH));

        addCastingOption(new Retrace());
    }
}
