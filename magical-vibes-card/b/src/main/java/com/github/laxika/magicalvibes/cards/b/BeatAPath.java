package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

public class BeatAPath extends Card {

    public BeatAPath() {
        target(TargetFilters.creature(), 0, 2)
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target()));
    }
}
