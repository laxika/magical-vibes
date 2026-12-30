package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.filter.PermanentStatAmountPredicate.Stat;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.GreatestDiscardedCardManaValue;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardHasGreatestAmongCardsPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "CMD", collectorNumber = "97")
@CardRegistration(set = "SCD", collectorNumber = "105")
@CardRegistration(set = "CM2", collectorNumber = "74")
public class ScytheSpecter extends Card {

    public ScytheSpecter() {
        // Flying is loaded from Scryfall metadata.
        // Whenever this creature deals combat damage to a player, each opponent discards a card.
        // Each player who discarded a card with the greatest mana value among them loses that much life.
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                new DiscardEffect(1, Subjects.eachOpponent()),
                new LoseLifeEffect(new GreatestDiscardedCardManaValue(), Subjects.playersThisWay(StepKind.DISCARD,
                        new CardHasGreatestAmongCardsPredicate(Stat.MANA_VALUE, Subjects.cardsThisWay(StepKind.DISCARD)))));
    }
}
