package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "40K", collectorNumber = "94")
public class Lictor extends Card {

    public Lictor() {
        // Pheromone Trail — when this creature enters, create a Tyranid Warrior token if a
        // creature entered the battlefield under an opponent's control this turn.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(
                        Conditions.anOpponent(Conditions.permanentsEnteredThisTurnAtLeast(1,
                                new CardTypePredicate(CardType.CREATURE)))),
                new CreateTokenEffect(
                        "Tyranid Warrior", 3, 3, CardColor.GREEN,
                        List.of(CardSubtype.TYRANID, CardSubtype.WARRIOR),
                        Set.of(Keyword.TRAMPLE), Set.of()));
    }
}
