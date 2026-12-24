package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseColorOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.CumulativeUpkeepEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MIR", collectorNumber = "34")
public class PrismaticCircle extends Card {

    public PrismaticCircle() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new CumulativeUpkeepEffect("{1}"));
        addStaticEffect(new ChooseColorOnEnterEffect());
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                ChooseDamageSourceEffect.matching(new PermanentHasSourceChosenColorPredicate(), "chosen color")
                        .andPrevent(PreventDamageEffect.toYou().onlyNextTime()),
                "The next time a source of your choice of the chosen color would deal damage to you this turn, prevent that damage."
        ));
    }
}
