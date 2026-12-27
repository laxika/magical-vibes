package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

@CardRegistration(set = "IKO", collectorNumber = "184")
@CardRegistration(set = "SLC", collectorNumber = "5")
@CardRegistration(set = "SLC", collectorNumber = "32")
@CardRegistration(set = "SPG", collectorNumber = "104")
public class EerieUltimatum extends Card {

    public EerieUltimatum() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.chosenFromYourGraveyard(ChooseCardEffect.upTo(
                        Subjects.cardsInYourGraveyard(new CardIsPermanentPredicate()), Integer.MAX_VALUE,
                        "permanent cards with different names from your graveyard to put onto the battlefield")
                .withDifferentNames()));
    }
}
