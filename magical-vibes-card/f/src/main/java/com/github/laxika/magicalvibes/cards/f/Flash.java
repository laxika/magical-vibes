package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "6ED", collectorNumber = "67")
@CardRegistration(set = "MIR", collectorNumber = "66")
@CardRegistration(set = "A25", collectorNumber = "57")
public class Flash extends Card {

    public Flash() {
        // You may put a creature card from your hand onto the battlefield. If you do, sacrifice it
        // unless you pay its mana cost reduced by {2}.
        addSpellEffect(PutCardsOntoBattlefieldEffect.fromYourHand(
                new CardTypePredicate(CardType.CREATURE), "a creature card"));
        addSpellEffect(UnlessPaysEffect.forEach(Subjects.returnedThisResolution(), Subjects.you(),
                PayManaCost.ofObjectAskedAbout(new Fixed(2)),
                unpaid -> new SacrificeSelfEffect(unpaid, Subjects.you())));
    }
}
