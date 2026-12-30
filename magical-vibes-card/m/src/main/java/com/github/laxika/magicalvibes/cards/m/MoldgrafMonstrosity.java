package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ISD", collectorNumber = "194")
@CardRegistration(set = "DSC", collectorNumber = "83")
@CardRegistration(set = "C18", collectorNumber = "156")
public class MoldgrafMonstrosity extends Card {

    public MoldgrafMonstrosity() {
        // When Moldgraf Monstrosity dies, exile it, then return two creature cards
        // at random from your graveyard to the battlefield.
        addTrigger(Triggers.dies(ObjectRelation.THIS), ExileCardsEffect.cards(Subjects.sourceCard()),
                        PutCardsOntoBattlefieldEffect.chosenFromYourGraveyard(ChooseCardEffect.atRandom(
                        Subjects.cardsInYourGraveyard(new CardTypePredicate(CardType.CREATURE)), new Fixed(2),
                        "creature cards in your graveyard")));
    }
}
