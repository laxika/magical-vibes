package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "CMM", collectorNumber = "213")
@CardRegistration(set = "CMM", collectorNumber = "531")
@CardRegistration(set = "CM2", collectorNumber = "4")
@CardRegistration(set = "C14", collectorNumber = "33")
@CardRegistration(set = "C21", collectorNumber = "164")
@CardRegistration(set = "C16", collectorNumber = "123")
public class DarettiScrapSavant extends Card {

    private static final String EMBLEM_TEXT =
            "Whenever an artifact is put into your graveyard from the battlefield, return that card "
                    + "to the battlefield at the beginning of the next end step.";

    public DarettiScrapSavant() {
        // +2: Discard up to two cards, then draw that many cards.
        addActivatedAbility(new ActivatedAbility(
                +2,
                List.of(SequenceEffect.of(DiscardAnyNumberEffect.upTo(2), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD)))),
                "+2: Discard up to two cards, then draw that many cards."
        ));

        // −2: Sacrifice an artifact. If you do, return target artifact card from your graveyard to the battlefield.
        PutCardsOntoBattlefieldEffect returnArtifact = PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(
                new CardTypePredicate(CardType.ARTIFACT));
        addActivatedAbility(new ActivatedAbility(
                -2,
                List.of(SequenceEffect.of(
                        new SacrificePermanentsEffect(1, new PermanentIsArtifactPredicate(), Subjects.you()),
                        new ConditionalEffect(HappenedThisWay.sacrificed(), returnArtifact))),
                "−2: Sacrifice an artifact. If you do, return target artifact card from your graveyard "
                        + "to the battlefield."
        ));

        // −10: You get an emblem with "Whenever an artifact is put into your graveyard from the battlefield,
        // return that card to the battlefield at the beginning of the next end step."
        addActivatedAbility(new ActivatedAbility(
                -10,
                List.of(new CreateEmblemEffect(
                        new TriggeredAbility(
                                Triggers.putIntoGraveyardFrom(Zone.BATTLEFIELD, Triggers.ARTIFACT,
                                        ObjectRelation.YOU_OWN),
                                RegisterDelayedStepTriggerEffect.aboutCardAtNext(
                        Triggers.endStep(ActivePlayer.ANY), Subjects.triggeringCards(), new PutCardsOntoBattlefieldEffect(Subjects.triggeringCards()))),
                        EMBLEM_TEXT)),
                "−10: You get an emblem with \"" + EMBLEM_TEXT + "\""
        ));
    }
}
