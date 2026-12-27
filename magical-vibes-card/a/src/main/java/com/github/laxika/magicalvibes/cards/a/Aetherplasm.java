package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.SourceIsOnBattlefield;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "GPT", collectorNumber = "22")
@CardRegistration(set = "RVR", collectorNumber = "34")
public class Aetherplasm extends Card {

    public Aetherplasm() {
        addTrigger(Triggers.blocks(), new MayEffect(
                new ConditionalEffect(
                        new SourceIsOnBattlefield(), SequenceEffect.of(
                        ReturnToHandEffect.self(),
                        PutCardsOntoBattlefieldEffect.fromYourHand(new CardTypePredicate(CardType.CREATURE),
                                "a creature card", put -> put.enteringBlocking(Subjects.triggering())))),
                "Return Aetherplasm to its owner's hand?"));
    }
}
