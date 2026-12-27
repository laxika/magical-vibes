package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

@CardRegistration(set = "8ED", collectorNumber = "227")
@CardRegistration(set = "MMQ", collectorNumber = "218")
public class ThievesAuction extends Card {

    public ThievesAuction() {
        // A repetition is each player's choice in turn; it ends once nobody could put another card onto the battlefield.
        addSpellEffect(ExileTargetPermanentEffect.all(new PermanentNotPredicate(new PermanentIsTokenPredicate())));
        addSpellEffect(RepeatEffect.untilNoOne(StepKind.RETURN,
                RepeatEffect.forEachPlayerStartingWithYou(SequenceEffect.of(
                        ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.EXILE),
                                "one of the exiled cards to put onto the battlefield tapped under your control")
                                .by(Subjects.triggeringPlayer()),
                        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                                .enteringTapped().underControlOf(Subjects.triggeringPlayer())))));
    }
}
