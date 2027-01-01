package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsSourcePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "DMC", collectorNumber = "25")
@CardRegistration(set = "DMC", collectorNumber = "75")
public class RosnakhtHeirOfRohgahh extends Card {

    public RosnakhtHeirOfRohgahh() {
        // Whenever you cast a spell that targets Rosnakht, create a 0/1 red Kobold creature token.
        addTrigger(Triggers.youCastSpell().withStackEntryFilter(new StackEntryTargetsSourcePredicate()),
                CreateTokenEffect.creature("Kobolds of Kher Keep", 0, 1, CardColor.RED, CardSubtype.KOBOLD));
    }
}
