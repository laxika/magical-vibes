package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtCombatDamageToPlayerThisTurnPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "NCC", collectorNumber = "41")
@CardRegistration(set = "NCC", collectorNumber = "142")
public class WaveOfRats extends Card {

    public WaveOfRats() {
        addCastingOption(AlternateHandCast.blitz("{4}{B}"));

        addTrigger(Triggers.dies(new PermanentDealtCombatDamageToPlayerThisTurnPredicate(), ObjectRelation.THIS),
                new PutCardsOntoBattlefieldEffect(Subjects.triggeringCards()));
    }
}
