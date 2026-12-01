package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ExileCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.condition.TargetSpellMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsXPredicate;

import java.util.List;

@CardRegistration(set = "BOK", collectorNumber = "33")
@CardRegistration(set = "UMA", collectorNumber = "51")
public class DisruptingShoal extends Card {

    public DisruptingShoal() {
        // Any spell may be targeted; its mana value is checked against X as this spell resolves.
        addSpellEffect(new ConditionalEffect(new TargetSpellMatches(new StackEntryManaValueEqualsXPredicate()),
                new CounterSpellEffect()));
        addCastingOption(new AlternateHandCast(List.of(
                ExileCardsFromHandCastingCost.withManaValueX(new CardColorPredicate(CardColor.BLUE), "blue"))));
    }
}
