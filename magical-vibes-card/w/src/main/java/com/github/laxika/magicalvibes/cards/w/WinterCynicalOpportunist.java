package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DSC", collectorNumber = "7")
public class WinterCynicalOpportunist extends Card {

    public WinterCynicalOpportunist() {
        addTrigger(Triggers.attacks(), new MillEffect(3, Subjects.you()));
        addTrigger(Triggers.endStep(ActivePlayer.YOU), new MayEffect(SequenceEffect.of(
                ChooseCardEffect.upTo(Subjects.cardsInYourGraveyard(null), Integer.MAX_VALUE,
                                "cards from your graveyard with four or more card types among them")
                        .withCardTypesAmongThemAtLeast(4),
                ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)),
                new ConditionalEffect(HappenedThisWay.exiled(), SequenceEffect.of(
                        ChooseCardEffect.oneOf(Subjects.cardsThisWay(StepKind.EXILE, new CardIsPermanentPredicate()),
                                "a permanent card exiled this way"),
                        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                                .withCounters(CounterType.FINALITY, 1)))),
                "Exile any number of cards from your graveyard?"));
    }
}
