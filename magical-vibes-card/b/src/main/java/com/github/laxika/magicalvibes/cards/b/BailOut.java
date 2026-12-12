package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.Overloaded;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YDFT", collectorNumber = "7")
public class BailOut extends Card {

    public BailOut() {
        addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{2}{B}{B}"))));

        SequenceEffect returnAndDamage = SequenceEffect.of(
                new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()).enteringTapped(),
                DealDamageEffect.to(Subjects.eachOpponent(), 1).dealtBy(Subjects.returnedThisResolutionOrSource()));
        addSpellEffect(new ConditionalReplacementEffect(
                new Overloaded(),
                GrantEffectToTargetEffect.untilEndOfTurn(new TriggeredAbility(Triggers.dies(ObjectRelation.THIS), returnAndDamage)),
                GrantEffectToTargetEffect.untilEndOfTurn(new TriggeredAbility(Triggers.dies(ObjectRelation.THIS), returnAndDamage), Subjects.creaturesYouControl())));
        target(TargetFilters.creatureYouControl());
    }
}
