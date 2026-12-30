package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsHistoricPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "ACR", collectorNumber = "11")
public class WhatMustBeDone extends Card {

    public WhatMustBeDone() {
        var artifactOrCreature = new PermanentAnyOfPredicate(List.of(
                new PermanentIsArtifactPredicate(),
                new PermanentIsCreaturePredicate()));
        var historicPermanent = new CardAllOfPredicate(List.of(
                new CardIsPermanentPredicate(),
                new CardIsHistoricPredicate()));
        var returnHistoricPermanent = PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(historicPermanent)
                .withEntryCounter(CounterType.PLUS_ONE_PLUS_ONE, 2, CardType.CREATURE);

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Let the World Burn",
                        DestroyTargetPermanentEffect.all(artifactOrCreature)),
                new ChooseOneEffect.ChooseOneOption(
                        "Release Juno",
                        returnHistoricPermanent)
        )));
    }
}
