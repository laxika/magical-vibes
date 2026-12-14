package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardHasCounterInExilePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

public class DragonKamisEgg extends Card {

    public DragonKamisEgg() {
        addTrigger(Triggers.creatureDies(
                        new PermanentHasSubtypePredicate(CardSubtype.DRAGON),
                        ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL),
                CastCardEffect.of(Subjects.exiledCardsAsYouSeeThem(Subjects.you(),
                                new CardHasCounterInExilePredicate(CounterType.HATCHING)),
                        new CardTypePredicate(CardType.CREATURE))
                        .ifTheSpellMatchesFilter()
                        .withoutPayingItsManaCost());
    }
}
