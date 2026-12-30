package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.LifeGainedThisTurn;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardStatAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "BOT", collectorNumber = "2")
@CardRegistration(set = "BOT", collectorNumber = "17")
public class RatchetFieldMedic extends Card {

    public RatchetFieldMedic() {
        setBackFaceCard(new RatchetRescueRacer());
        addCastingOption(AlternateHandCast.moreThanMeetsTheEye("{1}{W}"));

        PutCardsOntoBattlefieldEffect returnArtifact = PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(
                new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.ARTIFACT),
                        CardStatAmountPredicate.manaValueAtMost(new LifeGainedThisTurn(CountScope.CONTROLLER)))))
                .enteringTapped();
        addTrigger(Triggers.youGainLife(),
                new MayEffect(
                        SequenceEffect.of(new TransformSelfEffect(),
                                new ConditionalEffect(HappenedThisWay.transformed(),
                                        new QueueReflexiveAbilityEffect(returnArtifact))),
                        "Convert Ratchet?"));
    }

    @Override
    public String getBackFaceClassName() {
        return "RatchetRescueRacer";
    }
}
