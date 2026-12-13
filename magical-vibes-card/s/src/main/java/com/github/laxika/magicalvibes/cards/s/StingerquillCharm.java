package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "150")
public class StingerquillCharm extends Card {

    public StingerquillCharm() {
        // Choose one —
        addSpellEffect(new ChooseOneEffect(List.of(
                // • Stingerquill Charm deals 3 damage to any target.
                new ChooseOneEffect.ChooseOneOption("Stingerquill Charm deals 3 damage to any target",
                        DealDamageEffect.toAnyTarget(3)),
                // • Target creature gains first strike and deathtouch until end of turn.
                new ChooseOneEffect.ChooseOneOption("Target creature gains first strike and deathtouch until end of turn",
                        new GrantKeywordEffect(Set.of(Keyword.FIRST_STRIKE, Keyword.DEATHTOUCH), Subjects.target()),
                        new PermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), "Target must be a creature.")),
                // • Create a 2/2 colorless Wizard Soldier creature token named Cadet. It gains haste until end of turn.
                new ChooseOneEffect.ChooseOneOption("Create a 2/2 Cadet token. It gains haste until end of turn",
                        List.of(new CreateTokenEffect(1, "Cadet", 2, 2, null,
                                        List.of(CardSubtype.WIZARD, CardSubtype.SOLDIER), Set.of(), Set.of()),
                                new GrantKeywordEffect(Keyword.HASTE, Subjects.createdThisResolution())))
        )));
    }
}
