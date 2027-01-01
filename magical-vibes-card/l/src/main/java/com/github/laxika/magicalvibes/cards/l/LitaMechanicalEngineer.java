package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TLE", collectorNumber = "4")
public class LitaMechanicalEngineer extends Card {

    public LitaMechanicalEngineer() {
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                new UntapPermanentsEffect(
                        Subjects.controlledBy(Subjects.you(),
                                new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                                        new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate()), new PermanentAllOfPredicate(List.of(
                                new PermanentIsArtifactPredicate(),
                                new PermanentIsCreaturePredicate())))))));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{3}{W}",
                List.of(CreateTokenEffect.artifact("Zeppelin", CardSubtype.VEHICLE).withPowerToughness(5, 5)
                        .withKeywords(Keyword.FLYING)
                        .withActivatedAbilities(List.of(new ActivatedAbility(
                                false,
                                null,
                                List.of(new CrewCost(3), AnimatePermanentsEffect.crew()),
                                "Crew 3")))),
                "{3}{W}, {T}: Create a 5/5 colorless Vehicle artifact token named Zeppelin with flying and crew 3."
        ));
    }
}
