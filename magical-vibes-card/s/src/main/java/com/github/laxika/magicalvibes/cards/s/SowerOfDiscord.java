package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerChosenBySourcePredicate;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.DamagedPlayer;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "CMM", collectorNumber = "187")
@CardRegistration(set = "CMM", collectorNumber = "522")
@CardRegistration(set = "C18", collectorNumber = "19")
public class SowerOfDiscord extends Card {

    public SowerOfDiscord() {
        addStaticEffect(ChoosePlayerOnEnterEffect.players(2));
        addTrigger(Triggers.sourceDealsDamage(ObjectRelation.ANY).to(Recipient.player(DamagedPlayer.ANY)).byOneOrMore()
                        .withDamagedPlayerFilter(new PlayerChosenBySourcePredicate()),
                new LoseLifeEffect(new EventValue(), Subjects.except(Subjects.chosenPlayers(), Subjects.triggeringPlayer())));
    }
}
