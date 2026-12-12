package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.TriggeringPermanentManaValue;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "NCC", collectorNumber = "62")
@CardRegistration(set = "NCC", collectorNumber = "162")
public class NextOfKin extends Card {

    public NextOfKin() {
        target(TargetFilters.creature());

        // "With lesser mana value" than the creature that died, as it last existed: at most its mana value minus one.
        CardPredicate lesserCreature = new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE),
                new CardManaValueAtMostAmountPredicate(
                        new Sum(new TriggeringPermanentManaValue(), new Fixed(-1)))));
        addTrigger(Triggers.creatureDies(ObjectRelation.ENCHANTED),
                ChooseCardEffect.upTo(Subjects.allOf(Subjects.cardsInYourHand(lesserCreature),
                                Subjects.cardsInYourCommandZone(lesserCreature)), 1,
                        "a creature card with lesser mana value to put onto the battlefield"),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                new ConditionalEffect(HappenedThisWay.returned(),
                        RegisterDelayedStepTriggerEffect.aboutCardAtNext(Triggers.endStep(ActivePlayer.ANY),
                                        Subjects.sourceCard(),
                                        new PutCardsOntoBattlefieldEffect(Subjects.sourceCard())
                                                .underControlOf(Subjects.you())
                                                .attachedTo(Subjects.returnedThisResolution()))
                                .alsoAboutPutOntoBattlefield()));
    }
}
