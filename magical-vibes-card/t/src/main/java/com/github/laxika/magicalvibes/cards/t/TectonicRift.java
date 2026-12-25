package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "M12", collectorNumber = "157")
@CardRegistration(set = "M19", collectorNumber = "162")
@CardRegistration(set = "M20", collectorNumber = "161")
public class TectonicRift extends Card {

    public TectonicRift() {
        // Destroy target land. Creatures without flying can't block this turn.
        target(TargetFilters.land())
                .addSpellEffect(new DestroyTargetPermanentEffect(false))
                .addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new CantBlockEffect(
                        Subjects.controlledBy(Subjects.eachPlayer(),
                                new PermanentNotPredicate(new PermanentHasKeywordPredicate(Keyword.FLYING))))));
    }
}
