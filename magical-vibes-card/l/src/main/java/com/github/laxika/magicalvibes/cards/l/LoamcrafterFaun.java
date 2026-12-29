package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;

import java.util.List;

@CardRegistration(set = "WOC", collectorNumber = "19")
@CardRegistration(set = "WOC", collectorNumber = "55")
@CardRegistration(set = "EOC", collectorNumber = "99")
public class LoamcrafterFaun extends Card {

    public LoamcrafterFaun() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(SequenceEffect.of(
                        DiscardAnyNumberEffect.matching(new CardTypePredicate(CardType.LAND), "land cards"),
                        new ConditionalEffect(new HappenedThisWay(StepKind.DISCARD),
                                QueueReflexiveAbilityEffect.withEventValue(
                                        new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                                                new CardAllOfPredicate(List.of(
                                                        new CardIsPermanentPredicate(),
                                                        new CardNotPredicate(new CardTypePredicate(CardType.LAND)))),
                                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD, new EventValue())),
                                        new AmountThisWay(StepKind.DISCARD)))),
                "Discard one or more land cards?"));
    }
}
