package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedByCreaturesMatchingPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "TMP", collectorNumber = "64")
public class Fylamarid extends Card {

    public Fylamarid() {
        // Flying is auto-loaded from Scryfall.
        // This creature can't be blocked by blue creatures.
        addStaticEffect(new CantBeBlockedByCreaturesMatchingPredicateEffect(
                new PermanentColorInPredicate(Set.of(CardColor.BLUE))));

        // {U}: Target creature becomes blue until end of turn.
        addActivatedAbility(new ActivatedAbility(
                false, "{U}",
                List.of(BecomeColorsEffect.of(CardColor.BLUE, Subjects.target(), Duration.UNTIL_END_OF_TURN)),
                "{U}: Target creature becomes blue until end of turn.",
                TargetFilters.creature()
        ));
    }
}
