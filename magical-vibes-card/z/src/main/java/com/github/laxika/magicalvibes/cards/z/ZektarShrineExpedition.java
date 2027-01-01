package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ZEN", collectorNumber = "155")
public class ZektarShrineExpedition extends Card {

    public ZektarShrineExpedition() {
        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL),
                new MayEffect(PutCountersEffect.onSelf(CounterType.QUEST),
                        "Put a quest counter on Zektar Shrine Expedition?"));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new RemoveCounterFromSourceCost(3, CounterType.QUEST),
                        new SacrificeSelfCost(),
                        CreateTokenEffect.creature("Elemental", 7, 1, CardColor.RED, CardSubtype.ELEMENTAL)
                                .withKeywords(Keyword.TRAMPLE, Keyword.HASTE).exiledAtNextEndStep()
                ),
                "Remove three quest counters from Zektar Shrine Expedition and sacrifice it: "
                        + "Create a 7/1 red Elemental creature token with trample and haste. "
                        + "Exile it at the beginning of the next end step."
        ));
    }
}
