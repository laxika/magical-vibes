package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

@CardRegistration(set = "AER", collectorNumber = "68")
public class PerilousPredicament extends Card {

    public PerilousPredicament() {
        PermanentPredicate artifact = new PermanentIsArtifactPredicate();
        addSpellEffect(ChoosePermanentsEffect.eachChoosesOneOfEach(Subjects.eachOpponent(), Subjects.allCreatures(),
                "an artifact creature and a nonartifact creature to sacrifice",
                new ChoosePermanentsEffect.Each(artifact, "an artifact creature"),
                new ChoosePermanentsEffect.Each(new PermanentNotPredicate(artifact), "a nonartifact creature"))
                .toSacrifice());
        addSpellEffect(new SacrificeSelfEffect(Subjects.thisWay(StepKind.CHOOSE), Subjects.eachOpponent()));
    }
}
