package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

@CardRegistration(set = "SOI", collectorNumber = "172")
@CardRegistration(set = "DTK", collectorNumber = "148")
@CardRegistration(set = "SIR", collectorNumber = "168")
public class MagmaticChasm extends Card {

    public MagmaticChasm() {
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new CantBlockEffect(Subjects.controlledBy(
                Subjects.eachPlayer(), new PermanentNotPredicate(new PermanentHasKeywordPredicate(Keyword.FLYING))))));
    }
}
