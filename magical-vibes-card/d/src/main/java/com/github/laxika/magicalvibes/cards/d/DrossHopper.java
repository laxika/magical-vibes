package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "SOM", collectorNumber = "60")
public class DrossHopper extends Card {

    public DrossHopper() {
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(SacrificePermanentCost.creature(), new GrantKeywordEffect(Keyword.FLYING, Subjects.source())),
                "Sacrifice a creature: Dross Hopper gains flying until end of turn."
        ));
    }
}
