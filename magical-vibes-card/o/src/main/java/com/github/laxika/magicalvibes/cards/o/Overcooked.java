package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PlayersCantGainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "YWOE", collectorNumber = "11")
public class Overcooked extends Card {

    public Overcooked() {
        addStaticEffect(new PlayersCantGainLifeEffect());

        Condition celebration = Conditions.permanentsEnteredThisTurnAtLeast(2,
                new CardNotPredicate(new CardTypePredicate(CardType.LAND)));
        addTrigger(Triggers.endStep(ActivePlayer.YOU), SequenceEffect.of(
                new ConditionalEffect(celebration,
                        ConjureCardsEffect.named("WOE", "129", ConjureDestination.ontoBattlefield())),
                new ConditionalEffect(new NotCondition(celebration), CreateTokenEffect.ofFoodToken(1))));
    }
}
