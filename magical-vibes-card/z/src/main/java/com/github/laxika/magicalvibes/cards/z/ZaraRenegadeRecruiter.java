package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LCC", collectorNumber = "297")
public class ZaraRenegadeRecruiter extends Card {

    public ZaraRenegadeRecruiter() {
        // "Whenever Zara attacks, look at defending player's hand. You may put a creature card from it onto the
        // battlefield under your control tapped and attacking that player or a planeswalker they control. Return that
        // creature to its owner's hand at the beginning of the next end step."
        addTrigger(Triggers.attacks(),
                RevealCardsFromHandEffect.hand(Subjects.defendingPlayer()).seenOnlyBy(Subjects.you()),
                ChooseCardEffect.upTo(Subjects.revealedThisWay(new CardTypePredicate(CardType.CREATURE)), 1,
                        "a creature card to put onto the battlefield tapped and attacking"),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .underControlOf(Subjects.you())
                        .enteringTapped()
                        .attacking(AttackTargetRestriction.playerOrTheirPlaneswalkers(Subjects.defendingPlayer())),
                RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(
                        Triggers.endStep(ActivePlayer.ANY), new ReturnToHandEffect(Subjects.returnedThisResolution())));
    }
}
