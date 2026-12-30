package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FIC", collectorNumber = "450")
public class RinoaAngelWing extends Card {

    public RinoaAngelWing() {
        PermanentHasKeywordPredicate flying = new PermanentHasKeywordPredicate(Keyword.FLYING);
        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU), SequenceEffect.of(
                BoostEffect.creaturesYouControl(1, 1, flying),
                new GrantKeywordEffect(Keyword.VIGILANCE, Subjects.creaturesYouControl(), flying)));

        SequenceEffect returnAttacker = PutCardsOntoBattlefieldEffect.oneOf(
                Subjects.triggeringCards(new CardTypePredicate(CardType.CREATURE)),
                put -> put.putByYouUnderControlOf(Subjects.ownersOf(Subjects.cardsThisWay(StepKind.CHOOSE)))
                        .enteringTapped()
                        .withCounters(CounterType.FLYING, 1));
        addTrigger(new TriggerCondition(Triggers.creatureDies(
                                new PermanentIsAttackingPredicate(),
                                ObjectRelation.YOU_CONTROL)),
                TriggerOptions.ONE_OR_MORE.withLimit(TriggerLimit.DO_ONLY_ONCE_EACH_TURN),
                new MayEffect(returnAttacker, "Return one of those creature cards to the battlefield?"));
    }
}
