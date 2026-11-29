package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "TMP", collectorNumber = "204")
public class Shocker extends Card {

    public Shocker() {
        // Whenever this creature deals damage to a player, that player discards all the cards in
        // their hand, then draws that many cards. The damaged player rides on the trigger's
        // (non-targeting) target.
        addTrigger(Triggers.dealsDamageToPlayer(), SequenceEffect.of(new DiscardHandEffect(Subjects.targetPlayer()),
                new DrawCardEffect(new AmountThisWay(StepKind.DISCARD), Subjects.targetPlayerDeclaredElsewhere())));
    }
}
