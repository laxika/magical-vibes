package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardMayPlayThisTurnEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.DamagedPlayer;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SPG", collectorNumber = "6")
@CardRegistration(set = "LCC", collectorNumber = "217")
public class BreechesBrazenPlunderer extends Card {

    public BreechesBrazenPlunderer() {
        addTrigger(Triggers.sourceDealsDamage(ObjectRelation.YOU_CONTROL).to(Recipient.player(DamagedPlayer.OPPONENT))
                        .onceEachEvent()
                        .withFilter(new PermanentHasSubtypePredicate(CardSubtype.PIRATE))
                        .withDamageSourceSpellFilter(new CardSubtypePredicate(CardSubtype.PIRATE)),
                new ExileTopCardMayPlayThisTurnEffect(1, false).fromLibraryOf(Subjects.triggeringPlayer())
                        .withManaAsThoughAnyColor());
    }
}
