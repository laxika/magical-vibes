package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.List;

@CardRegistration(set = "TMT", collectorNumber = "86")
@CardRegistration(set = "TMT", collectorNumber = "234")
public class BroadcastTakeover extends Card {

    public BroadcastTakeover() {
        PermanentPredicate opponentArtifact = new PermanentAllOfPredicate(List.of(
                new PermanentIsArtifactPredicate(),
                new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate())
        ));
        addSpellEffect(GainControlOfTargetEffect.of(Subjects.narrowed(Subjects.allPermanents(), opponentArtifact),
                Duration.UNTIL_END_OF_TURN));
        addSpellEffect(new UntapPermanentsEffect(Subjects.thisWay(StepKind.GAIN_CONTROL)));
        addSpellEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.thisWay(StepKind.GAIN_CONTROL)));
    }
}
