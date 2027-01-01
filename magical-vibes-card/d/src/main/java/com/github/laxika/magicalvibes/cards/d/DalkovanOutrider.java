package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreatedPermanentsAtEndStepEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "YTDM", collectorNumber = "20")
public class DalkovanOutrider extends Card {

    public DalkovanOutrider() {
        addTrigger(Triggers.attacks(),
                CreateTokenEffect.creature("Warrior", 1, 1, CardColor.RED, CardSubtype.WARRIOR).withAmount(2)
                        .tappedAndAttacking(),
                new SacrificeCreatedPermanentsAtEndStepEffect());
        addTrigger(Triggers.sacrificed(null, ObjectRelation.YOU_CONTROL),
                PerpetuallyBoostCardEffect.toCards(
                        Subjects.topmostCardInYourLibrary(new CardTypePredicate(CardType.CREATURE)), 1, 1));
    }
}
