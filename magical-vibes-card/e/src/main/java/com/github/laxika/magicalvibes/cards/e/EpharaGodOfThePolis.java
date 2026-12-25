package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.AnotherPermanentEnteredLastTurn;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCardTypeFromAttachedPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "BNG", collectorNumber = "145")
@CardRegistration(set = "SLD", collectorNumber = "72")
@CardRegistration(set = "PIO", collectorNumber = "305")
public class EpharaGodOfThePolis extends Card {

    public EpharaGodOfThePolis() {
        addStaticEffect(new ConditionalEffect(
                new NotCondition(Conditions.devotionAtLeast(7, ManaColor.WHITE, ManaColor.BLUE)),
                new RemoveCardTypeFromAttachedPermanentEffect(CardType.CREATURE, Subjects.source())));
        addTrigger(Triggers.upkeep(ActivePlayer.ANY),
                TriggerOptions.DEFAULT.withInterveningIf(
                        new AnotherPermanentEnteredLastTurn(new CardTypePredicate(CardType.CREATURE))),
                new DrawCardEffect(1));
    }
}
