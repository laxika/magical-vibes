package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseColorOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;

import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;

@CardRegistration(set = "10E", collectorNumber = "49")
@CardRegistration(set = "9ED", collectorNumber = "48")
@CardRegistration(set = "8ED", collectorNumber = "50")
@CardRegistration(set = "MMQ", collectorNumber = "51")
public class StoryCircle extends Card {

    public StoryCircle() {
        addStaticEffect(new ChooseColorOnEnterEffect());
        addActivatedAbility(new ActivatedAbility(false, "{W}", ChooseDamageSourceEffect.matching(new PermanentHasSourceChosenColorPredicate(), "chosen color")
                .andPrevent(PreventDamageEffect.toYou().onlyNextTime()), "{W}: The next time a source of the chosen color would deal damage to you this turn, prevent that damage."));
    }
}
