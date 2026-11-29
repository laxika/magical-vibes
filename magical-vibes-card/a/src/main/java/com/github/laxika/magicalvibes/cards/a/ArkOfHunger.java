package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AllowCastTargetCardFromGraveyardThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOS", collectorNumber = "173")
@CardRegistration(set = "SOS", collectorNumber = "344")
public class ArkOfHunger extends Card {

    public ArkOfHunger() {
        // Whenever one or more cards leave your graveyard, this artifact deals 1 damage
        // to each opponent and you gain 1 life.
        addTrigger(new TriggerCondition(Triggers.leavesGraveyard(null, ObjectRelation.YOU_OWN)),
                TriggerOptions.ONE_OR_MORE, SequenceEffect.of(
                DealDamageEffect.to(Subjects.eachOpponent(), 1), new GainLifeEffect(1)));

        // {T}: Mill a card. You may play that card this turn.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new MillEffect(1, Subjects.you()),
                        AllowCastTargetCardFromGraveyardThisTurnEffect.of(Subjects.cardsThisWay(StepKind.MILL), false)),
                "{T}: Mill a card. You may play that card this turn."
        ));
    }
}
