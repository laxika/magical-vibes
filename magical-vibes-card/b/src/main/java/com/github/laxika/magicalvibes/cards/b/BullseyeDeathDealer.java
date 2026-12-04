package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "MSH", collectorNumber = "209")
public class BullseyeDeathDealer extends Card {

    public BullseyeDeathDealer() {
        CardNotPredicate nonlandCard = new CardNotPredicate(new CardTypePredicate(CardType.LAND));

        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                new ChooseOneEffect(List.of(
                        new ChooseOneEffect.ChooseOneOption(
                                "Sacrifice an artifact",
                                SequenceEffect.of(
                                        new SacrificePermanentsEffect(1, new PermanentIsArtifactPredicate(), Subjects.you()),
                                        new ConditionalEffect(HappenedThisWay.sacrificed(), new QueueReflexiveAbilityEffect(
                                                DealDamageEffect.toAnyTarget(2))))),
                        new ChooseOneEffect.ChooseOneOption(
                                "Discard a nonland card",
                                SequenceEffect.of(
                                        DiscardEffect.matching(1, Subjects.you(), nonlandCard),
                                        new ConditionalEffect(HappenedThisWay.discarded(), new QueueReflexiveAbilityEffect(
                                                DealDamageEffect.toAnyTarget(2)))))
                )),
                "Sacrifice an artifact or discard a nonland card to deal 2 damage?"
        ));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{3}",
                List.of(
                        new SacrificePermanentCost(new PermanentIsArtifactPredicate(), "an artifact", false),
                        DealDamageEffect.toAnyTarget(2)
                ),
                "{3}, {T}, Sacrifice an artifact: Bullseye deals 2 damage to any target."
        ));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{3}",
                List.of(
                        new DiscardCardTypeCost(nonlandCard, "nonland"),
                        DealDamageEffect.toAnyTarget(2)
                ),
                "{3}, {T}, Discard a nonland card: Bullseye deals 2 damage to any target."
        ));
    }
}
