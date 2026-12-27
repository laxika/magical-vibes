package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardNameAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SearchTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasNameChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "M10", collectorNumber = "73")
public class SphinxAmbassador extends Card {

    public SphinxAmbassador() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(), new SearchTargetLibraryEffect(1, null, LibrarySearchDestination.KEEP_IN_LIBRARY, false),
                new ChooseCardNameAtResolutionEffect().by(Subjects.targetPlayerDeclaredElsewhere()),
                new ConditionalEffect(HappenedThisWay.toACard(StepKind.SEARCH, new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardNotPredicate(new CardHasNameChosenThisResolutionPredicate())))),
                        new MayEffect(new PutCardsOntoBattlefieldEffect(Subjects.foundThisWay())
                                .underControlOf(Subjects.you()),
                                "Put the card you found onto the battlefield under your control?")),
                new ShuffleLibraryEffect(Subjects.targetPlayerDeclaredElsewhere()));
    }
}
