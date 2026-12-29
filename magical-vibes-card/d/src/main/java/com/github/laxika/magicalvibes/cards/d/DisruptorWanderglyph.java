package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LCI", collectorNumber = "253")
public class DisruptorWanderglyph extends Card {

    public DisruptorWanderglyph() {
        addTrigger(Triggers.attacks(),
                ExileCardsEffect.cards(Subjects.targetCard(null, GraveyardSearchScope.OPPONENT_GRAVEYARD)));
    }
}
