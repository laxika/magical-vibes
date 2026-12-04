package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfAndReturnFrontEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.SourceFightsTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

public class TheGrandEvolution extends Card {

    public TheGrandEvolution() {
        // The milled cards are found wherever they went, a public zone a replacement moved them to included (CR 701.17c).
        addTrigger(Triggers.chapter(1), SequenceEffect.of(
                new MillEffect(10, Subjects.you()),
                ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.MILL, new CardTypePredicate(CardType.CREATURE)), 2,
                        "up to two creature cards from among the milled cards"),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .underControlOf(Subjects.you())));

        target(TargetFilters.creatureYouControl(), 0, 99)
                .addTrigger(Triggers.chapter(2),
                        DistributeCountersAmongTargetsEffect.chosenAmongTargetCreatures(
                                CounterType.PLUS_ONE_PLUS_ONE, new Fixed(7)));
        setSagaChapterTargetFilter(2, Set.of(TargetFilters.creatureYouControl()));

        addTrigger(Triggers.chapter(3), SequenceEffect.of(
                new GrantActivatedAbilityEffect(
                        new ActivatedAbility(
                                false,
                                "{1}",
                                List.of(new SourceFightsTargetCreatureEffect()),
                                "{1}: This creature fights target creature you don't control.",
                                TargetFilters.creatureAnOpponentControls()),
                        Subjects.otherCreaturesYouControl(),
                        null,
                        Duration.UNTIL_END_OF_TURN),
                new ExileSelfAndReturnFrontEffect()));
    }
}
