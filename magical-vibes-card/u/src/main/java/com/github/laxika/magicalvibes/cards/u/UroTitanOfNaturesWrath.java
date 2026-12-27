package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExileNCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.SourceWasCastWithEscape;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "THB", collectorNumber = "229")
@CardRegistration(set = "THB", collectorNumber = "343")
@CardRegistration(set = "SLD", collectorNumber = "222")
@CardRegistration(set = "M3C", collectorNumber = "277")
@CardRegistration(set = "MB2", collectorNumber = "93")
public class UroTitanOfNaturesWrath extends Card {

    public UroTitanOfNaturesWrath() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new ConditionalEffect(new NotCondition(new SourceWasCastWithEscape()), new SacrificeSelfEffect()));
        addTrigger(Triggers.enters(ObjectRelation.THIS), triggerEffect());
        addTrigger(Triggers.attacks(), triggerEffect());

        addCastingOption(new GraveyardCast(null, "{G}{G}{U}{U}", List.of(
                new ExileNCardsFromGraveyardCastingCost(null, "other cards", 5)),
                null, false, false, true));
    }

    private static SequenceEffect triggerEffect() {
        return SequenceEffect.of(
                new GainLifeEffect(3),
                new DrawCardEffect(1),
                new MayEffect(
                        PutCardsOntoBattlefieldEffect.fromYourHand(new CardTypePredicate(CardType.LAND), "a land card"),
                        "Put a land card from your hand onto the battlefield?"));
    }
}
