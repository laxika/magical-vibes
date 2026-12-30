package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SHM", collectorNumber = "75")
@CardRegistration(set = "MM2", collectorNumber = "91")
@CardRegistration(set = "ECC", collectorNumber = "84")
@CardRegistration(set = "NCC", collectorNumber = "257")
@CardRegistration(set = "WOC", collectorNumber = "115")
@CardRegistration(set = "C17", collectorNumber = "121")
public class PuppeteerClique extends Card {

    public PuppeteerClique() {
        // Flying and Persist are auto-loaded from Scryfall (Persist is handled by the engine).
        // When this creature enters, put target creature card from an opponent's graveyard onto
        // the battlefield under your control. It gains haste. At the beginning of your next end
        // step, exile it.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                PutCardsOntoBattlefieldEffect.targetFromAnOpponentsGraveyard(new CardTypePredicate(
                        CardType.CREATURE)),
                new GrantKeywordEffect(Keyword.HASTE, Subjects.returned(), Duration.PERMANENT),
                RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(
                        Triggers.endStep(ActivePlayer.YOU),
                        new ExileTargetPermanentEffect(Subjects.triggering())));
    }
}
