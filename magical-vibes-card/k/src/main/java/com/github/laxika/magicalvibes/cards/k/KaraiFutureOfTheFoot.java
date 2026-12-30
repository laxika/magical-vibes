package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.CameUnderControlThisTurn;
import com.github.laxika.magicalvibes.model.condition.CastForAlternateCost;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;

@CardRegistration(set = "TMT", collectorNumber = "151")
public class KaraiFutureOfTheFoot extends Card {

    public KaraiFutureOfTheFoot() {
        addSneak("{2}{W}{B}");

        // Sneak is Karai's only alternative cost, and she can only have been cast for it this turn
        // while she is still the permanent that entered this turn.
        AllOf sneakCostPaidThisTurn = new AllOf(List.of(new CastForAlternateCost(), new CameUnderControlThisTurn()));
        // "Return target creature card … If her sneak cost was paid this turn, instead return that card to the
        // battlefield": which return happens can't change before the ability resolves, so each is an ability of its
        // own whose event condition picks it, and only one asks for its target (one ability with a shared graveyard
        // target is a later fix).
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                TriggerOptions.DEFAULT.withEventCondition(new NotCondition(sneakCostPaidThisTurn)),
                returnCreatureToHand());
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                TriggerOptions.DEFAULT.withEventCondition(sneakCostPaidThisTurn),
                returnCreatureToBattlefield());
    }

    private PutCardsIntoHandEffect returnCreatureToHand() {
        return PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE));
    }

    private PutCardsOntoBattlefieldEffect returnCreatureToBattlefield() {
        return PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE));
    }
}
