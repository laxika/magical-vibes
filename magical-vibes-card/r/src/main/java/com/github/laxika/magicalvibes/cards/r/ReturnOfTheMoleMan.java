package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MSC", collectorNumber = "729")
public class ReturnOfTheMoleMan extends Card {

    public ReturnOfTheMoleMan() {
        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL),
                new MayEffect(new MillEffect(2, Subjects.you()), "Mill two cards?"));

        CardsInGraveyard permanentCardsInGraveyard = new CardsInGraveyard(
                new CardIsPermanentPredicate(), CountScope.CONTROLLER);
        addActivatedAbility(new ActivatedAbility(
                false,
                "{5}{G}",
                List.of(new SacrificeSelfCost(), moloidTokens(permanentCardsInGraveyard)),
                "{5}{G}, Sacrifice Return of the Mole Man: Create X 1/1 green Minion creature tokens named Moloid, where X is the number of permanent cards in your graveyard. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }

    private static CreateTokenEffect moloidTokens(CardsInGraveyard amount) {
        return CreateTokenEffect.creature("Moloid", 1, 1, CardColor.GREEN, CardSubtype.MINION).withAmount(amount)
                .withAbilities(List.of(new TriggeredAbility(Triggers.attacks(),
                        new MayEffect(new MillEffect(1, Subjects.you()), "Mill a card?"))));
    }
}
