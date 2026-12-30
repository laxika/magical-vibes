package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileIfItWouldLeaveEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "KTK", collectorNumber = "182")
public class KheruLichLord extends Card {

    public KheruLichLord() {
        // At the beginning of your upkeep, you may pay {2}{B}. If you do, return a creature card
        // at random from your graveyard to the battlefield. It gains flying, trample, and haste.
        // Exile that card at the beginning of your next end step, or if it would leave the battlefield.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), UnlessPaysEffect.youMayPay("{2}{B}", SequenceEffect.of(
                ChooseCardEffect.atRandom(
                        Subjects.cardsInYourGraveyard(new CardTypePredicate(CardType.CREATURE)),
                        "a creature card"),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                new GrantKeywordEffect(
                        Set.of(Keyword.FLYING, Keyword.TRAMPLE, Keyword.HASTE),
                        Subjects.returnedThisResolution(),
                        Duration.PERMANENT),
                RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(
                        Triggers.endStep(ActivePlayer.YOU),
                        new ExileTargetPermanentEffect(Subjects.triggering())),
                new ExileIfItWouldLeaveEffect(Subjects.returnedThisResolution()))).withPrompt("Pay {2}{B} to return a creature card at random from your graveyard to the battlefield?"));
    }
}
