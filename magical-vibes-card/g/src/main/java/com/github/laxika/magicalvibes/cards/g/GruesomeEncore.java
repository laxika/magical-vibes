package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileIfItWouldLeaveEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MBS", collectorNumber = "44")
public class GruesomeEncore extends Card {

    public GruesomeEncore() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromAnOpponentsGraveyard(new CardTypePredicate(
                CardType.CREATURE)));
        addSpellEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.returned(), Duration.PERMANENT));
        addSpellEffect(RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(
                Triggers.endStep(ActivePlayer.ANY),
                new ExileTargetPermanentEffect(Subjects.triggering())));
        addSpellEffect(new ExileIfItWouldLeaveEffect(Subjects.returned()));
    }
}
