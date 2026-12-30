package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "10E", collectorNumber = "52")
@CardRegistration(set = "EXO", collectorNumber = "23")
public class TreasureHunter extends Card {

    public TreasureHunter() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(
                new CardTypePredicate(CardType.ARTIFACT)), "Return an artifact from your graveyard to your hand?"));
    }
}
