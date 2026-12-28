package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.ExileTriggeringCreatureAndTrackWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FIC", collectorNumber = "445")
public class ChaosShrinesBlackCrystal extends Card {

    public ChaosShrinesBlackCrystal() {
        addTrigger(Triggers.nontokenCreatureDies(ObjectRelation.YOU_CONTROL),
                new ExileTriggeringCreatureAndTrackWithSourceEffect());
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                new MayEffect(
                        PutCardsOntoBattlefieldEffect.oneOf(
                                Subjects.exiledWithSourceMatching(new CardTypePredicate(CardType.CREATURE)),
                                put -> put.withCounters(CounterType.FINALITY, 1)),
                        "Put a creature card exiled with Chaos Shrine's Black Crystal onto the battlefield with a finality counter on it?"));
    }
}
