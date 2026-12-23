package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;

@CardRegistration(set = "WOE", collectorNumber = "104")
public class RowansGrimSearch extends Card {

    public RowansGrimSearch() {
        addStaticEffect(KickerEffect.bargain());
        addSpellEffect(new ConditionalEffect(
                new Kicked(),
                new LookAtTopCardsEffect(
                        new Fixed(4),
                        new Fixed(2),
                        null,
                        LookDestination.GRAVEYARD,
                        false,
                        LibrarySearchDestination.TOP_OF_LIBRARY,
                        true
                )
        ));
        addSpellEffect(new DrawCardEffect(2));
        addSpellEffect(new LoseLifeEffect(2));
    }
}
