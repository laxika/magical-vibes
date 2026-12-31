package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.ControllerControlsCommander;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FIC", collectorNumber = "25")
@CardRegistration(set = "FIC", collectorNumber = "108")
public class SOLDIERMilitaryProgram extends Card {

    public SOLDIERMilitaryProgram() {
        var commander = new ControllerControlsCommander();
        var options = List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Create a 1/1 white Soldier creature token",
                        CreateTokenEffect.whiteSoldier(1)),
                new ChooseOneEffect.ChooseOneOption(
                        "Put a +1/+1 counter on each of up to two Soldiers you control",
                        SequenceEffect.of(
                                ChoosePermanentsEffect.upTo(2, Subjects.controlledBy(Subjects.you(),
                                                new PermanentHasSubtypePredicate(CardSubtype.SOLDIER)),
                                        "up to two Soldiers you control"),
                                new PutCountersEffect(Subjects.thisWay(StepKind.CHOOSE),
                                        CounterType.PLUS_ONE_PLUS_ONE, 1))));

        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                ChooseOneEffect.oneOrMoreWhen(options, commander));
    }
}
