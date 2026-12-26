package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "XLN", collectorNumber = "24")
@CardRegistration(set = "LCC", collectorNumber = "133")
public class MavrenFeinDuskApostle extends Card {

    public MavrenFeinDuskApostle() {
        // Whenever one or more nontoken Vampires you control attack,
        // create a 1/1 white Vampire creature token with lifelink.
        addTrigger(Triggers.youAttack(),
                TriggerOptions.DEFAULT.withEventCondition(
                        Conditions.attackedWith(new PermanentAllOfPredicate(List.of(
                                        new PermanentHasSubtypePredicate(CardSubtype.VAMPIRE),
                                        new PermanentNotPredicate(new PermanentIsTokenPredicate())
                                )))),
                new CreateTokenEffect("Vampire", 1, 1, CardColor.WHITE,
                        List.of(CardSubtype.VAMPIRE), Set.of(Keyword.LIFELINK), Set.of()));
    }
}
