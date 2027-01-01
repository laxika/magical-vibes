package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "INR", collectorNumber = "250")
@CardRegistration(set = "VOW", collectorNumber = "249")
@CardRegistration(set = "DBL", collectorNumber = "516")
public class TorensFistOfTheAngels extends Card {

    public TorensFistOfTheAngels() {
        // Training is driven automatically by the Scryfall-loaded TRAINING keyword.

        // Whenever you cast a creature spell, create a 1/1 green and white Human Soldier
        // creature token with training.
        addTrigger(Triggers.youCastSpell().withFilter(new CardTypePredicate(CardType.CREATURE)),
                CreateTokenEffect.creature("Human Soldier", 1, 1, List.of(CardColor.GREEN, CardColor.WHITE),
                        CardSubtype.HUMAN, CardSubtype.SOLDIER)
                        .withKeywords(Keyword.TRAINING));
    }
}
