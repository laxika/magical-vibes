package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "ELD", collectorNumber = "36")
@CardRegistration(set = "ELD", collectorNumber = "341")
@CardRegistration(set = "MOC", collectorNumber = "217")
public class WorthyKnight extends Card {

    public WorthyKnight() {
        // Whenever you cast a Knight spell, create a 1/1 white Human creature token.
        addTrigger(Triggers.youCastSpell().withFilter(new CardSubtypePredicate(CardSubtype.KNIGHT)),
                CreateTokenEffect.creature("Human", 1, 1, CardColor.WHITE, CardSubtype.HUMAN));
    }
}
