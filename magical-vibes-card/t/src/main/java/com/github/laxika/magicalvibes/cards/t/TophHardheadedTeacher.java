package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.EarthbendTargetLandEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "TLA", collectorNumber = "246")
public class TophHardheadedTeacher extends Card {

    public TophHardheadedTeacher() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                SequenceEffect.of(
                        new DiscardEffect(1, Subjects.you()),
                        new ConditionalEffect(HappenedThisWay.discarded(),
                                new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                                        new CardAnyOfPredicate(List.of(
                                                new CardTypePredicate(CardType.INSTANT),
                                                new CardTypePredicate(CardType.SORCERY))),
                                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1).exactly()))),
                "Discard a card to return target instant or sorcery card from your graveyard to your hand?"));

        target(TargetFilters.landYouControl()).addTrigger(Triggers.youCastSpell()
                        .withFilter(new CardNotPredicate(new CardSubtypePredicate(CardSubtype.LESSON))),
                new EarthbendTargetLandEffect(1));
        target(TargetFilters.landYouControl()).addTrigger(Triggers.youCastSpell()
                        .withFilter(new CardSubtypePredicate(CardSubtype.LESSON)),
                new EarthbendTargetLandEffect(1),
                new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 1));
    }
}
