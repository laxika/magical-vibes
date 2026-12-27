package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostAmountPredicate;
import java.util.List;

@CardRegistration(set = "SOS", collectorNumber = "202")
@CardRegistration(set = "SOS", collectorNumber = "352")
public class MindIntoMatter extends Card {

    public MindIntoMatter() {
        // Draw X cards. Then you may put a permanent card with mana value X or less
        // from your hand onto the battlefield tapped.
        addSpellEffect(new DrawCardEffect(new XValue()));
        addSpellEffect(new MayEffect(
                PutCardsOntoBattlefieldEffect.fromYourHandTapped(new CardAllOfPredicate(List.of(
                                new CardIsPermanentPredicate(),
                                new CardManaValueAtMostAmountPredicate(new XValue()))),
                        "a permanent card with mana value X or less"),
                "Put a permanent card with mana value X or less from your hand onto the battlefield tapped?"
        ));
    }
}
