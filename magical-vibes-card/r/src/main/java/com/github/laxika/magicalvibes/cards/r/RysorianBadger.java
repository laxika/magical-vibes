package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.AssignNoCombatDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "HML", collectorNumber = "96")
public class RysorianBadger extends Card {

    public RysorianBadger() {
        // "Whenever this creature attacks and isn't blocked, you may exile up to two target creature
        // cards from defending player's graveyard. If you do, you gain 1 life for each card exiled
        // this way and this creature assigns no combat damage this turn."
        // The cards are chosen from the defending player's graveyard as the trigger goes on the
        // stack; the "you may" is decided on resolution, and both riders only apply when at least one
        // card was exiled.
        addTrigger(Triggers.attacksUnblocked(),
                new MayEffect(SequenceEffect.of(
                        ExileCardsEffect.cards(Subjects.targetGraveyardCards(new CardTypePredicate(CardType.CREATURE),
                                GraveyardSearchScope.THAT_PLAYERS_GRAVEYARD, 2)),
                        new ConditionalEffect(HappenedThisWay.exiled(), SequenceEffect.of(
                                new GainLifeEffect(new AmountThisWay(StepKind.EXILE)),
                                new AssignNoCombatDamageEffect()))),
                        "Exile the chosen cards from the defending player's graveyard?"));
    }
}
