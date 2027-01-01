package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


/**
 * History of Benalia — {1}{W}{W} Enchantment — Saga
 *
 * (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
 * I, II — Create a 2/2 white Knight creature token with vigilance.
 * III — Knights you control get +2/+1 until end of turn.
 */
@CardRegistration(set = "DOM", collectorNumber = "21")
@CardRegistration(set = "YBRO", collectorNumber = "31")
public class HistoryOfBenalia extends Card {

    public HistoryOfBenalia() {
        // Chapter I: Create a 2/2 white Knight creature token with vigilance
        addTrigger(Triggers.chapter(1), CreateTokenEffect.creature("Knight", 2, 2, CardColor.WHITE, CardSubtype.KNIGHT)
                .withKeywords(Keyword.VIGILANCE));

        // Chapter II: Same as chapter I
        addTrigger(Triggers.chapter(2), CreateTokenEffect.creature("Knight", 2, 2, CardColor.WHITE, CardSubtype.KNIGHT)
                .withKeywords(Keyword.VIGILANCE));

        // Chapter III: Knights you control get +2/+1 until end of turn
        addTrigger(Triggers.chapter(3), BoostEffect.permanentsYouControl(
                2, 1, new PermanentHasSubtypePredicate(CardSubtype.KNIGHT)
        ));
    }
}
