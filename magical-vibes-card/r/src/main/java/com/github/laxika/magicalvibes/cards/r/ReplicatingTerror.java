package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;

@CardRegistration(set = "YDSK", collectorNumber = "10")
public class ReplicatingTerror extends Card {

    public ReplicatingTerror() {
        addSpellEffect(new SacrificePermanentsEffect(1, new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(), new PermanentNotPredicate(new PermanentIsTokenPredicate()))),
                Subjects.eachOpponent()));
        addSpellEffect(ConjureCardsEffect.duplicateOf(Subjects.departedThisWay(StepKind.SACRIFICE),
                ConjureDestination.intoGraveyard()));
    }
}
