package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GiveRadCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "PIP", collectorNumber = "49")
@CardRegistration(set = "PIP", collectorNumber = "332")
@CardRegistration(set = "PIP", collectorNumber = "577")
@CardRegistration(set = "PIP", collectorNumber = "860")
public class ScreechingScorchbeast extends Card {

    public ScreechingScorchbeast() {
        addTrigger(Triggers.attacks(), new GiveRadCountersEffect(2, Subjects.eachPlayer()));

        CreateTokenEffect zombieMutant =
                CreateTokenEffect.creature("Zombie Mutant", 2, 2, CardColor.BLACK,
                        CardSubtype.ZOMBIE, CardSubtype.MUTANT)
                        .withAmount(new EventValue());
        addTrigger(new TriggerCondition(Triggers.mills(Triggers.NONLAND, ObjectRelation.ANY)),
                TriggerOptions.ONE_OR_MORE.withLimit(TriggerLimit.DO_ONLY_ONCE_EACH_TURN),
                new MayEffect(
                        zombieMutant,
                        "Create that many Zombie Mutant tokens?"));
    }
}
