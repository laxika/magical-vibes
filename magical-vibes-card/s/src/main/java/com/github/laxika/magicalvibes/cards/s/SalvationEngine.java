package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DFT", collectorNumber = "27")
public class SalvationEngine extends Card {

    public SalvationEngine() {
        addActivatedAbility(new ActivatedAbility(false, null,
                List.of(new CrewCost(6), AnimatePermanentsEffect.crew()),
                "Crew 6"));

        addStaticEffect(new StaticBoostEffect(2, 2, Subjects.otherCreaturesYouControl(),
                new PermanentIsArtifactPredicate()));

        addTrigger(Triggers.attacks(), new PutCardsOntoBattlefieldEffect(Subjects.upToOneTargetCard(
                new CardTypePredicate(CardType.ARTIFACT),
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                .underControlOf(Subjects.you()));
    }
}
