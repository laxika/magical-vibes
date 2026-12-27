package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SOI", collectorNumber = "195")
@CardRegistration(set = "SIR", collectorNumber = "187")
public class BriarbridgePatrol extends Card {

    public BriarbridgePatrol() {
        addTrigger(Triggers.dealsDamageToCreature().toOneOrMore(),
                CreateTokenEffect.ofClueToken(1));
        addTrigger(Triggers.endStep(ActivePlayer.ANY),
                TriggerOptions.DEFAULT.withInterveningIf(
                        Conditions.permanentsSacrificedThisTurnAtLeast(3, new CardSubtypePredicate(CardSubtype.CLUE))),
                PutCardsOntoBattlefieldEffect.fromYourHand(new CardTypePredicate(CardType.CREATURE), "a creature card"));
    }
}
