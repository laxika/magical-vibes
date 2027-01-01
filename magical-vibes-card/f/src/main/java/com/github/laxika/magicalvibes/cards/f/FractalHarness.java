package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateXTokenWithXCountersEffect;
import com.github.laxika.magicalvibes.model.effect.DoublePlusOneCountersOnTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOC", collectorNumber = "268")
@CardRegistration(set = "C21", collectorNumber = "61")
public class FractalHarness extends Card {

    public FractalHarness() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new CreateXTokenWithXCountersEffect(
                        CreateTokenEffect.creature("Fractal", 0, 0, List.of(CardColor.GREEN, CardColor.BLUE), CardSubtype.FRACTAL)
                        , new XValue(), CounterType.PLUS_ONE_PLUS_ONE),
                AttachSourceEquipmentToTargetCreatureEffect.toCreatedPermanent(Subjects.source()));
        addTrigger(Triggers.attacks(), new DoublePlusOneCountersOnTargetCreatureEffect(Subjects.triggering()));
        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
