package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnAllCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "WOE", collectorNumber = "23")
public class ThePrincessTakesFlight extends Card {

    public ThePrincessTakesFlight() {
        target(TargetFilters.creature(), 0, 1)
                .addTrigger(Triggers.chapter(1), new ExileTargetPermanentEffect().withSource());

        target(TargetFilters.creatureYouControl())
                .addTrigger(Triggers.chapter(2),
                        BoostEffect.target(2, 2),
                        new GrantKeywordEffect(Keyword.FLYING, Subjects.target()));

        addTrigger(Triggers.chapter(3), new ReturnAllCardsExiledWithSourceEffect());
    }
}
