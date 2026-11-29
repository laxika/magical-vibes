package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.NoteAmountEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterGlobalTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "VIS", collectorNumber = "94")
public class SongOfBlood extends Card {

    public SongOfBlood() {
        addSpellEffect(new MillEffect(4, Subjects.you()));
        addSpellEffect(new NoteAmountEffect(
                AmountThisWay.milledIntoGraveyard(new CardTypePredicate(CardType.CREATURE))));
        addSpellEffect(new RegisterGlobalTriggeredAbilityEffect(new TriggeredAbility(Triggers.creatureAttacks(),
                BoostEffect.target(AmountThisWay.noted(), new Fixed(0)))));
    }
}
