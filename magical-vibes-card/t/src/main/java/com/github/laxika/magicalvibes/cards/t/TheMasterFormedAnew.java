package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CopyCreatureCardInGraveyardOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnExiledCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasCounterInExilePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WHO", collectorNumber = "143")
@CardRegistration(set = "WHO", collectorNumber = "426")
@CardRegistration(set = "WHO", collectorNumber = "542")
@CardRegistration(set = "WHO", collectorNumber = "748")
@CardRegistration(set = "WHO", collectorNumber = "1017")
@CardRegistration(set = "WHO", collectorNumber = "1133")
public class TheMasterFormedAnew extends Card {

    public TheMasterFormedAnew() {
        addTrigger(Triggers.youCastThisSpell(), new MayEffect(
                SequenceEffect.of(
                        ChoosePermanentsEffect.exactly(1,
                                Subjects.controlledBy(Subjects.you(), new PermanentIsCreaturePredicate()),
                                "a creature you control").toExile(),
                        new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)),
                        PutCounterOnExiledCardsEffect.onCardsExiledThisWay(CounterType.TAKEOVER)),
                "Exile a creature you control and put a takeover counter on it?"));
        addStaticEffect(CopyCreatureCardInGraveyardOnEnterEffect.of(Subjects.exiledCards(new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE),
                new CardHasCounterInExilePredicate(CounterType.TAKEOVER))))));
    }
}
