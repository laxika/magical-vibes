package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "CSP", collectorNumber = "100")
public class Thermopod extends Card {

    public Thermopod() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{S}",
                List.of(new GrantKeywordEffect(Keyword.HASTE, Subjects.source())),
                "{S}: This creature gains haste until end of turn."
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(SacrificePermanentCost.creature(), new AwardManaEffect(ManaColor.RED)),
                "Sacrifice a creature: Add {R}."
        ));
    }
}
