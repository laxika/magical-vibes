package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.AmassGoblinsEffect;

@CardRegistration(set = "WAR", collectorNumber = "64")
public class RelentlessAdvance extends Card {

    public RelentlessAdvance() {
        addSpellEffect(new AmassGoblinsEffect(3, CardSubtype.ZOMBIE));
    }
}
