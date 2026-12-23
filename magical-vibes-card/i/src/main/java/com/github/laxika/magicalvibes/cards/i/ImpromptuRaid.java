package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import java.util.List;

@CardRegistration(set = "SHM", collectorNumber = "209")
public class ImpromptuRaid extends Card {

    public ImpromptuRaid() {
        CardPredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{R/G}",
                List.of(new RevealTopCardOfLibraryEffect(Subjects.you()),
                        new PutCardsOntoBattlefieldEffect(Subjects.revealedThisWay(creatureCard))
                                .underControlOf(Subjects.you()),
                        new PutExiledCardsIntoOwnersGraveyardEffect(
                                Subjects.revealedThisWay(new CardNotPredicate(creatureCard))),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution(), Duration.PERMANENT),
                        RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(
                                Triggers.endStep(ActivePlayer.ANY), SacrificeSelfEffect.ofTriggeringPermanent())),
                "{2}{R/G}: Reveal the top card of your library. If it isn't a creature card, put it "
                        + "into your graveyard. Otherwise, put that card onto the battlefield. That creature "
                        + "gains haste. Sacrifice it at the beginning of the next end step."));
    }
}
