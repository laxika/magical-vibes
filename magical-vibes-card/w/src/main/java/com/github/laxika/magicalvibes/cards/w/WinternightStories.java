package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.HarmonizeCast;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "TDM", collectorNumber = "67")
public class WinternightStories extends Card {

    public WinternightStories() {
        addSpellEffect(new DrawCardEffect(3));
        addSpellEffect(UnlessPaysEffect.unlessYouPay(new DiscardCardTypeCost(new CardTypePredicate(CardType.CREATURE), "creature"),
                new DiscardEffect(2, Subjects.you())));
        addCastingOption(new HarmonizeCast("{4}{U}"));
    }
}
