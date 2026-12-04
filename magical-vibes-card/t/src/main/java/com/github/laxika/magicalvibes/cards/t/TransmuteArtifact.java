package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TransmuteArtifactSearchEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;

@CardRegistration(set = "ATQ", collectorNumber = "14")
@CardRegistration(set = "ME4", collectorNumber = "69")
public class TransmuteArtifact extends Card {

    public TransmuteArtifact() {
        addSpellEffect(new SacrificePermanentsEffect(1, new PermanentIsArtifactPredicate(), Subjects.you()));
        addSpellEffect(new ConditionalEffect(HappenedThisWay.sacrificed(), new TransmuteArtifactSearchEffect()));
    }
}
