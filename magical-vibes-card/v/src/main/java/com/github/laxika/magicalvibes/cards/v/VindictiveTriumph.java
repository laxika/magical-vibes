package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "162")
public class VindictiveTriumph extends Card {

    public VindictiveTriumph() {
        // Exile target creature or planeswalker. If its mana value (as it last existed) was 3 or less, return it
        // tapped under your control and exile it at the beginning of the next end step.
        target(new PermanentPredicateTargetFilter(
                new PermanentAnyOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsPlaneswalkerPredicate())),
                "Target must be a creature or planeswalker"))
                .addSpellEffect(new ExileTargetPermanentEffect())
                .addSpellEffect(new ConditionalEffect(
                        new TargetPermanentMatches(new PermanentMaxManaValuePredicate(3)),
                        SequenceEffect.of(
                                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.EXILE))
                                        .enteringTapped()
                                        .underControlOf(Subjects.you()),
                                RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(
                                        Triggers.endStep(ActivePlayer.ANY),
                                        new ExileTargetPermanentEffect(Subjects.triggering())))));
    }
}
