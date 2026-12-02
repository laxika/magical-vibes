package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.filter.CardHasCardTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardTypeAtResolutionEffect;


@CardRegistration(set = "MH1", collectorNumber = "193")
@CardRegistration(set = "OTC", collectorNumber = "213")
public class WindingWay extends Card {

    public WindingWay() {
        CardHasCardTypeChosenThisResolutionPredicate ofChosenType = new CardHasCardTypeChosenThisResolutionPredicate();
        addSpellEffect(ChooseCardTypeAtResolutionEffect.oneOf(CardType.CREATURE, CardType.LAND));
        addSpellEffect(RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new Fixed(4)));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.revealedThisWay(ofChosenType)));
        addSpellEffect(new PutExiledCardsIntoOwnersGraveyardEffect(Subjects.restRevealedThisWay(ofChosenType)));
    }
}
