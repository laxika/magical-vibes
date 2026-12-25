package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "CON", collectorNumber = "13")
@CardRegistration(set = "DDH", collectorNumber = "20")
public class NacatlHuntPride extends Card {

    public NacatlHuntPride() {
        // Vigilance is auto-loaded from Scryfall.

        // {R}, {T}: Target creature can't block this turn.
        addActivatedAbility(new ActivatedAbility(true, "{R}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target())),
                "{R}, {T}: Target creature can't block this turn.",
                TargetFilters.creature()));

        // {G}, {T}: Target creature blocks this turn if able.
        addActivatedAbility(new ActivatedAbility(true, "{G}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBlockEachCombatEffect(), Subjects.target())),
                "{G}, {T}: Target creature blocks this turn if able.",
                TargetFilters.creature()));
    }
}
