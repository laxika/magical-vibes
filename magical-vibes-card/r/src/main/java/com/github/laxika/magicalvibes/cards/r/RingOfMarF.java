package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterNextDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "ME1", collectorNumber = "163")
@CardRegistration(set = "ARN", collectorNumber = "68")
public class RingOfMarF extends Card {

    public RingOfMarF() {
        addActivatedAbility(new ActivatedAbility(true, "{5}",
                List.of(new ExileSelfCost(), RegisterNextDrawReplacementEffect.of(SequenceEffect.of(
                        ChooseCardEffect.oneOf(Subjects.cardsOutsideTheGame(Subjects.you(), null),
                        "a card you own from outside the game"),
                        new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE))))),
                "{5}, {T}, Exile this artifact: The next time you would draw a card this turn, instead put a card you own from outside the game into your hand."));
    }
}
