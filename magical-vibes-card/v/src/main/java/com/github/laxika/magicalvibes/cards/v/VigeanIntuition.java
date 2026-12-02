package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.filter.CardHasCardTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardTypeAtResolutionEffect;

@CardRegistration(set = "DIS", collectorNumber = "136")
public class VigeanIntuition extends Card {

    public VigeanIntuition() {
        CardHasCardTypeChosenThisResolutionPredicate ofChosenType = new CardHasCardTypeChosenThisResolutionPredicate();
        addSpellEffect(new ChooseCardTypeAtResolutionEffect());
        addSpellEffect(RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new Fixed(4)));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.revealedThisWay(ofChosenType)));
        addSpellEffect(new PutExiledCardsIntoOwnersGraveyardEffect(Subjects.restRevealedThisWay(ofChosenType)));
    }
}
