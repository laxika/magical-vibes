package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

@CardRegistration(set = "M14", collectorNumber = "152")
@CardRegistration(set = "EMA", collectorNumber = "146")
@CardRegistration(set = "PIO", collectorNumber = "378")
public class SeismicStomp extends Card {

    public SeismicStomp() {
        // Creatures without flying can't block this turn.
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new CantBlockEffect(Subjects.controlledBy(
                Subjects.eachPlayer(), new PermanentNotPredicate(new PermanentHasKeywordPredicate(Keyword.FLYING))))));
    }
}
