package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;

@CardRegistration(set = "FIN", collectorNumber = "150")
public class RandomEncounter extends Card {

    public RandomEncounter() {
        addSpellEffect(new ShuffleLibraryEffect(false));
        addSpellEffect(new MillEffect(4, Subjects.you()));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(
                Subjects.cardsThisWay(StepKind.MILL, new CardTypePredicate(CardType.CREATURE)))
                .underControlOf(Subjects.you())
                .enteringWith(new GrantKeywordEffect(Keyword.HASTE, Subjects.target(), Duration.PERMANENT)));
        addSpellEffect(RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(
                Triggers.endStep(ActivePlayer.ANY), new ReturnToHandEffect(Subjects.returnedThisResolution())));
        addCastingOption(new FlashbackCast("{6}{R}{R}"));
    }
}
