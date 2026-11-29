package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

import java.util.List;

@CardRegistration(set = "MKM", collectorNumber = "127")
@CardRegistration(set = "MKM", collectorNumber = "348")
public class FugitiveCodebreaker extends Card {

    public FugitiveCodebreaker() {
        CardsInGraveyard instantSorceryCount = new CardsInGraveyard(new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT),
                new CardTypePredicate(CardType.SORCERY)
        )), CountScope.CONTROLLER);

        addMorph("{5}{R}", instantSorceryCount);
        addTrigger(Triggers.turnedFaceUp(null, ObjectRelation.THIS), SequenceEffect.of(new DiscardHandEffect(), new DrawCardEffect(new Fixed(3))));
    }
}
