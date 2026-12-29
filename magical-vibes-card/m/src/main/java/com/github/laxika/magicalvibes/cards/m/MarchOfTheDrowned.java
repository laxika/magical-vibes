package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "XLN", collectorNumber = "112")
public class MarchOfTheDrowned extends Card {

    public MarchOfTheDrowned() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Return target creature card from your graveyard to your hand",
                        new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                                new CardTypePredicate(CardType.CREATURE),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1).exactly())),
                new ChooseOneEffect.ChooseOneOption(
                        "Return two target Pirate cards from your graveyard to your hand",
                        new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                                new CardSubtypePredicate(CardSubtype.PIRATE),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2).exactly()))
        )));
    }
}
