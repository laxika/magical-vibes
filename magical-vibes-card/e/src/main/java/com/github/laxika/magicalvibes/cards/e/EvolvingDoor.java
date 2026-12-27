package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.SacrificedPermanentColorCount;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorCountEqualsAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "SNC", collectorNumber = "144")
public class EvolvingDoor extends Card {

    public EvolvingDoor() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(
                        SacrificePermanentCost.creature().snapshottingPermanent(),
                        new SearchLibraryEffect(new CardAllOfPredicate(List.of(
                                new CardTypePredicate(CardType.CREATURE),
                                new CardColorCountEqualsAmountPredicate(new Sum(
                                        new SacrificedPermanentColorCount(), new Fixed(1))))),
                                LibrarySearchDestination.EXILE),
                        CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE))),
                "{1}, {T}, Sacrifice a creature: Count the colors of the sacrificed creature, then search your "
                        + "library for a creature card that's exactly that many colors plus one. Exile that card, "
                        + "then shuffle. You may cast the exiled card. Activate only as a sorcery.",
                null,
                null,
                null,
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }
}
