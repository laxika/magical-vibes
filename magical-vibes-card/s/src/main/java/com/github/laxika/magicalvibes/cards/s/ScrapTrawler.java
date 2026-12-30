package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.TriggeringPermanentManaValue;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardStatAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "AER", collectorNumber = "175")
@CardRegistration(set = "KLR", collectorNumber = "267")
@CardRegistration(set = "BRR", collectorNumber = "49")
@CardRegistration(set = "MOC", collectorNumber = "373")
@CardRegistration(set = "C21", collectorNumber = "260")
public class ScrapTrawler extends Card {

    public ScrapTrawler() {
        PutCardsIntoHandEffect returnArtifact = PutCardsIntoHandEffect.targetFromYourGraveyard(
                new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.ARTIFACT),
                        CardStatAmountPredicate.manaValueLessThan(new TriggeringPermanentManaValue()))));
        addTriggeredAbility(new TriggeredAbility(List.of(
                new TriggerCondition(Triggers.dies(Triggers.ARTIFACT, ObjectRelation.ANOTHER_YOU_CONTROL)),
                new TriggerCondition(Triggers.dies(ObjectRelation.THIS))),
                TriggerOptions.DEFAULT, List.of(new EffectRegistration(returnArtifact))));
    }
}
