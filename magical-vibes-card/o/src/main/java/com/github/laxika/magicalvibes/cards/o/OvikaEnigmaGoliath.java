package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "ONE", collectorNumber = "213")
public class OvikaEnigmaGoliath extends Card {

    public OvikaEnigmaGoliath() {
        // Ward—{3}, Pay 3 life.
        addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(), UnlessPaysEffect.counterUnlessPays(3, 3));

        CreateTokenEffect phyrexianGoblin =
                CreateTokenEffect.creature("Phyrexian Goblin", 1, 1, CardColor.RED,
                        CardSubtype.PHYREXIAN, CardSubtype.GOBLIN)
                        .withAmount(new TargetSpellManaValue()).gainingUntilEndOfTurn(Keyword.HASTE);

        addTrigger(Triggers.youCastSpell().withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))),
                phyrexianGoblin);
    }
}
