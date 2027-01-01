package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;


@CardRegistration(set = "HOB", collectorNumber = "104")
public class TheMistyMountainsCold extends Card {

    public TheMistyMountainsCold() {
        // I, II, III, IV — Create a Treasure token. Then if you control four or more Treasures, sacrifice
        // this Saga. If you do, create a 6/6 red Dragon creature token with flying.
        CardEffect treasureThenDragon = SequenceEffect.of(
                CreateTokenEffect.ofTreasureToken(1),
                new ConditionalEffect(
                        Conditions.controlsAtLeast(4, new PermanentHasSubtypePredicate(CardSubtype.TREASURE)),
                        SequenceEffect.of(new SacrificeSelfEffect(),
                                new ConditionalEffect(HappenedThisWay.sacrificed(),
                                        CreateTokenEffect.creature("Dragon", 6, 6, CardColor.RED, CardSubtype.DRAGON)
                                                .withKeywords(Keyword.FLYING)))));
        addTrigger(Triggers.chapter(1), treasureThenDragon);
        addTrigger(Triggers.chapter(2), treasureThenDragon);
        addTrigger(Triggers.chapter(3), treasureThenDragon);
        addTrigger(Triggers.chapter(4), treasureThenDragon);
    }
}
