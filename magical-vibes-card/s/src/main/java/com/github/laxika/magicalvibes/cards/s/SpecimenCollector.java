package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MH2", collectorNumber = "64")
public class SpecimenCollector extends Card {

    public SpecimenCollector() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Squirrel", 1, 1, CardColor.GREEN, CardSubtype.SQUIRREL),
                CreateTokenEffect.creature("Crab", 0, 3, CardColor.BLUE, CardSubtype.CRAB));

        var tokenYouControl = new PermanentAllOfPredicate(List.of(
                new PermanentIsTokenPredicate(),
                new PermanentControlledBySourceControllerPredicate()));
        target(new PermanentPredicateTargetFilter(tokenYouControl, "Target must be a token you control"))
                .addTrigger(Triggers.dies(ObjectRelation.THIS), CreateTokenCopyOfTargetPermanentEffect.ofTarget());
    }
}
