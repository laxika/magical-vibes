package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "BRC", collectorNumber = "1")
@CardRegistration(set = "BRC", collectorNumber = "39")
@CardRegistration(set = "BRC", collectorNumber = "48")
public class MishraEminentOne extends Card {

    public MishraEminentOne() {
        PermanentPredicate noncreatureArtifact = new PermanentAllOfPredicate(List.of(
                new PermanentIsArtifactPredicate(),
                new PermanentNotPredicate(new PermanentIsCreaturePredicate())
        ));

        target(new ControlledPermanentPredicateTargetFilter(
                noncreatureArtifact, "Target must be a noncreature artifact you control"))
                .addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                        CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                                .except(CopyExceptions.named("Mishra's Warform").alsoStillA(CardType.CREATURE)
                                .alsoWithSubtypes(CardSubtype.CONSTRUCT).alsoWithBasePowerToughness(4, 4))
                                .gainingHaste().sacrificedAtNextEndStep());
    }
}
