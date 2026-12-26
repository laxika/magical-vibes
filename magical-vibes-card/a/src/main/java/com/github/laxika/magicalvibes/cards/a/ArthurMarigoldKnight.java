package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.LibrarySelectionFollowUp;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetPermanentToHandAtEndOfCombatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "BLC", collectorNumber = "41")
public class ArthurMarigoldKnight extends Card {

    public ArthurMarigoldKnight() {
        CardEffect ability = new LookAtTopCardsEffect(
                new Fixed(6),
                new Fixed(1),
                new CardTypePredicate(CardType.CREATURE),
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM,
                false,
                LibrarySearchDestination.BATTLEFIELD_TAPPED,
                true,
                false,
                null,
                false,
                0,
                false,
                false,
                false,
                false,
                0,
                LibrarySelectionFollowUp.enteringAttacking(
                        new ReturnTargetPermanentToHandAtEndOfCombatEffect(Subjects.searched())));
        addTrigger(Triggers.attacks(), TriggerOptions.DEFAULT.withEventCondition(Conditions.attackersAtLeast(2)),
                ability);
    }
}
