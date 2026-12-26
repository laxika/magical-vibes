package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardsToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ELD", collectorNumber = "138")
@CardRegistration(set = "ELD", collectorNumber = "365")
public class RobberOfTheRich extends Card {

    public RobberOfTheRich() {
        addTrigger(Triggers.attacks(),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.defendingPlayerHasMore(new CardsInHand(CountScope.CONTROLLER))),
                new ExileTopCardsToSourceEffect(1, false, false, Subjects.defendingPlayer()));
        addStaticEffect(new ConditionalEffect(
                Conditions.attackedWithCreaturesThisTurnAtLeast(1, new CardSubtypePredicate(CardSubtype.ROGUE)),
                new AllowCastFromCardsExiledWithSourceEffect(
                        true, null, false, false, 0, null,
                        false, false, false, true).withManaAsThoughAnyColor().mayOnlyCast()));
    }
}
