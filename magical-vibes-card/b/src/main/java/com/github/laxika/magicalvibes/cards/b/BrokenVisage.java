package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.TargetPower;
import com.github.laxika.magicalvibes.model.amount.TargetToughness;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreatedPermanentsAtEndStepEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "5ED", collectorNumber = "149")
@CardRegistration(set = "HML", collectorNumber = "43")
@CardRegistration(set = "ME2", collectorNumber = "81")
public class BrokenVisage extends Card {

    public BrokenVisage() {
        target(new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsAttackingPredicate(),
                        new PermanentNotPredicate(new PermanentIsArtifactPredicate())
                )),
                "Target must be a nonartifact attacking creature"
        )).addSpellEffect(new DestroyTargetPermanentEffect(true))
                .addSpellEffect(CreateTokenEffect.creature("Spirit", 0, 0, CardColor.BLACK, CardSubtype.SPIRIT)
                        .withPowerToughness(new TargetPower(true), new TargetToughness()))
                .addSpellEffect(new SacrificeCreatedPermanentsAtEndStepEffect());
    }
}
