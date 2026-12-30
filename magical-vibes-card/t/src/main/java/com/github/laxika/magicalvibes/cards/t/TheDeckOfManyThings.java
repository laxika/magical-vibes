package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ControllerLosesGameEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedEventTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.RollD20Effect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "AFR", collectorNumber = "241")
@CardRegistration(set = "SLD", collectorNumber = "2460")
public class TheDeckOfManyThings extends Card {

    public TheDeckOfManyThings() {
        SequenceEffect reanimateCreature = SequenceEffect.of(
                ChooseCardEffect.oneOf(Subjects.cardsInGraveyards(Subjects.eachPlayer(), new CardTypePredicate(CardType.CREATURE)),
                        "a creature card in a graveyard to put onto the battlefield"),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)).underControlOf(Subjects.you()),
                RegisterDelayedEventTriggerEffect.whenDies(Subjects.returnedThisResolution(), null,
                        new ControllerLosesGameEffect(Subjects.ownerOf(Subjects.triggering()))));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(RollD20Effect.withSubtractedAmount(
                        new CardsInHand(CountScope.CONTROLLER),
                        new DiscardHandEffect(),
                        PutCardsIntoHandEffect.chosenFromYourGraveyard(ChooseCardEffect.atRandom(Subjects.cardsInYourGraveyard(null), "a card in your graveyard")),
                        new DrawCardEffect(2),
                        reanimateCreature)),
                "{2}, {T}: Roll a d20 and subtract the number of cards in your hand."
        ));
    }
}
