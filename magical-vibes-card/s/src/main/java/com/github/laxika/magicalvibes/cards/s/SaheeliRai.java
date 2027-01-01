package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "KLD", collectorNumber = "186")
@CardRegistration(set = "KLR", collectorNumber = "207")
public class SaheeliRai extends Card {

    public SaheeliRai() {
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(new ScryEffect(1), DealDamageEffect.to(Subjects.eachOpponent(), 1)),
                "+1: Scry 1. Saheeli Rai deals 1 damage to each opponent."
        ));

        addActivatedAbility(new ActivatedAbility(
                -2,
                List.of(CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                        .except(CopyExceptions.stillA(CardType.ARTIFACT)).gainingHaste().exiledAtNextEndStep()),
                "−2: Create a token that's a copy of target artifact or creature you control, except it's an artifact in addition to its other types. That token gains haste. Exile it at the beginning of the next end step.",
                new ControlledPermanentPredicateTargetFilter(
                        new PermanentAnyOfPredicate(List.of(
                                new PermanentIsArtifactPredicate(),
                                new PermanentIsCreaturePredicate()
                        )),
                        "Target must be an artifact or creature you control"
                )
        ));

        addActivatedAbility(new ActivatedAbility(
                -7,
                List.of(new SearchLibraryEffect(
                        new Fixed(3),
                        new CardTypePredicate(CardType.ARTIFACT),
                        LibrarySearchDestination.BATTLEFIELD,
                        null,
                        true
                )),
                "−7: Search your library for up to three artifact cards with different names, put them onto the battlefield, then shuffle your library."
        ));
    }
}
