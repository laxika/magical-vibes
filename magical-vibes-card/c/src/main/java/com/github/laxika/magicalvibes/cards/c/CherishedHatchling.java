package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.FightEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.GrantFlashToCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityToCastSpellEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedControllerSpellCastTriggerEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "RIX", collectorNumber = "124")
public class CherishedHatchling extends Card {

    public CherishedHatchling() {
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                SequenceEffect.of(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                        new GrantFlashToCardTypeEffect(new CardSubtypePredicate(CardSubtype.DINOSAUR))),
                RegisterDelayedControllerSpellCastTriggerEffect.thisTurn(
                        new CardSubtypePredicate(CardSubtype.DINOSAUR), List.of(new GrantTriggeredAbilityToCastSpellEffect(
                        new TriggeredAbility(Triggers.enters(ObjectRelation.THIS),
                        new MayEffect(FightEffect.fightsTarget(Subjects.triggeringOrSource(),
                                new PermanentAllOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())
                                ))),
                                "Have it fight another target creature?")))))));
    }
}
