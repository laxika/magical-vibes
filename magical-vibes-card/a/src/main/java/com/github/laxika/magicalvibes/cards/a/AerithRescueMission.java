package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import java.util.List;

@CardRegistration(set = "FIN", collectorNumber = "5")
public class AerithRescueMission extends Card {

    public AerithRescueMission() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Take the Elevator",
                        CreateTokenEffect.colorlessCreature("Hero", 1, 1, CardSubtype.HERO).withAmount(3)),
                new ChooseOneEffect.ChooseOneOption(
                        "Take 59 Flights of Stairs",
                        List.of(new TapPermanentsEffect(Subjects.target()),
                                ChoosePermanentsEffect.exactly(1,
                                        Subjects.allTargets(), "a creature to put a counter on"),
                                new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.STUN)),
                        TargetFilters.creature(), null, 0, 3, false, null)
        )));
    }
}
