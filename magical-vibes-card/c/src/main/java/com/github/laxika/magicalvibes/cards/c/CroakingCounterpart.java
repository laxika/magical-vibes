package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "MID", collectorNumber = "215")
@CardRegistration(set = "DBL", collectorNumber = "215")
public class CroakingCounterpart extends Card {

    public CroakingCounterpart() {
        target(new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.FROG))
                )),
                "Target must be a non-Frog creature"
        )).addSpellEffect(CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                .except(CopyExceptions.withBasePowerToughness(1, 1).alsoOfCreatureTypes(CardSubtype.FROG)
                .alsoOfColor(CardColor.GREEN)));
        addCastingOption(new FlashbackCast("{3}{G}{U}"));
    }
}
