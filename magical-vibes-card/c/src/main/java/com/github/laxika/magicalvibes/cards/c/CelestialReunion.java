package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.BeholdCostPaid;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ManaValueBound;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "ECL", collectorNumber = "170")
@CardRegistration(set = "ECL", collectorNumber = "326")
public class CelestialReunion extends Card {

    public CelestialReunion() {
        addCastingCost(BeholdCost.optionalChosenCreatureType(2));
        addSpellEffect(new SearchLibraryEffect(
                new CardTypePredicate(CardType.CREATURE),
                LibrarySearchDestination.REVEAL_ONLY,
                new ManaValueBound(false, 0),
                false));
        // "Put that card onto the battlefield instead of putting it into your hand", before the shuffle.
        addSpellEffect(new ConditionalReplacementEffect(
                new AllOf(List.of(new BeholdCostPaid(),
                        HappenedThisWay.toACard(StepKind.SEARCH, new CardHasTypeChosenThisResolutionPredicate()))),
                new PutCardsIntoHandEffect(Subjects.foundThisWay()),
                new PutCardsOntoBattlefieldEffect(Subjects.foundThisWay())));
        addSpellEffect(new ShuffleLibraryEffect(false));
    }
}
