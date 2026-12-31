package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MAT", collectorNumber = "26")
@CardRegistration(set = "MAT", collectorNumber = "76")
@CardRegistration(set = "MAT", collectorNumber = "126")
@CardRegistration(set = "MAT", collectorNumber = "165")
@CardRegistration(set = "MAT", collectorNumber = "206")
public class CalixGuidedByFate extends Card {

    private static final PermanentPredicate NONLEGENDARY_ENCHANTMENT = new PermanentAllOfPredicate(List.of(
            new PermanentIsEnchantmentPredicate(),
            new PermanentNotPredicate(new PermanentHasSupertypePredicate(CardSupertype.LEGENDARY))));

    private static final PermanentPredicate CALIX_OR_ENCHANTED_CREATURE = new PermanentAnyOfPredicate(List.of(
            new PermanentIsSourcePermanentPredicate(),
            new PermanentIsEnchantedPredicate()));

    public CalixGuidedByFate() {
        target(TargetFilters.creature())
                .addTriggeredAbility(new TriggeredAbility(List.of(
                                new TriggerCondition(Triggers.enters(ObjectRelation.THIS)),
                                new TriggerCondition(Triggers.enters(Triggers.ENCHANTMENT,
                                        ObjectRelation.ANOTHER_YOU_CONTROL))),
                        TriggerOptions.DEFAULT, List.of(new EffectRegistration(
                                new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 1)))));

        addTrigger(Triggers.creatureYouControlDealsCombatDamageToPlayer().withFilter(CALIX_OR_ENCHANTED_CREATURE),
                TriggerOptions.DEFAULT.withLimit(TriggerLimit.DO_ONLY_ONCE_EACH_TURN),
                new MayEffect(
                        SequenceEffect.of(
                                ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(), NONLEGENDARY_ENCHANTMENT),
                                        "a nonlegendary enchantment you control to copy"),
                                new CreateTokenCopyOfTargetPermanentEffect().withSubject(Subjects.thisWay(StepKind.CHOOSE))),
                        "Create a token copy of a nonlegendary enchantment you control?"));
    }
}
