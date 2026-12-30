package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "NEO", collectorNumber = "220")
@CardRegistration(set = "SLD", collectorNumber = "1690")
public class GreasefangOkibaBoss extends Card {

    public GreasefangOkibaBoss() {
        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardSubtypePredicate(CardSubtype.VEHICLE)),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.returned(), Duration.PERMANENT),
                        RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(Triggers.endStep(ActivePlayer.YOU),
                                new ReturnToHandEffect(Subjects.returnedThisResolution())));
    }
}
