package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

import java.util.List;

@CardRegistration(set = "INR", collectorNumber = "142")
@CardRegistration(set = "INR", collectorNumber = "312")
@CardRegistration(set = "EMN", collectorNumber = "118")
@CardRegistration(set = "2X2", collectorNumber = "104")
@CardRegistration(set = "TSR", collectorNumber = "340")
@CardRegistration(set = "SIR", collectorNumber = "143")
public class BedlamReveler extends Card {

    public BedlamReveler() {
        // This spell costs {1} less to cast for each instant and sorcery card in your graveyard.
        addStaticEffect(new ReduceOwnCastCostEffect(
                new CardsInGraveyard(new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.INSTANT),
                        new CardTypePredicate(CardType.SORCERY))), CountScope.CONTROLLER)));

        // When this creature enters, discard your hand, then draw three cards.
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(new DiscardHandEffect(), new DrawCardEffect(new Fixed(3))));
    }
}
