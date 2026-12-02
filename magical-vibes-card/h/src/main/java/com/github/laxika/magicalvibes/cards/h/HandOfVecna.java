package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.EquipEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "AFR", collectorNumber = "246")
public class HandOfVecna extends Card {

    public HandOfVecna() {
        CardsInHand hand = new CardsInHand(CountScope.CONTROLLER);
        PermanentNamedPredicate vecna = new PermanentNamedPredicate("Vecna");

        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                ChoosePermanentsEffect.exactly(1, Subjects.allOf(Subjects.attachedCreature(),
                        Subjects.narrowed(Subjects.creaturesYouControl(), vecna)), "the creature that gets the boost"),
                BoostEffect.of(Subjects.thisWay(StepKind.CHOOSE), hand, hand));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(new PayLifeCost(hand), new EquipEffect()),
                "Equip—Pay 1 life for each card in your hand.",
                TargetFilters.creatureYouControl(),
                null,
                null,
                ActivationTimingRestriction.SORCERY_SPEED
        ));
        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
