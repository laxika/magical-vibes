package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "TSP", collectorNumber = "215")
@CardRegistration(set = "TSR", collectorNumber = "227")
public class ScrybRanger extends Card {

    public ScrybRanger() {
        addStaticEffect(new ProtectionFromColorsEffect(Set.of(CardColor.BLUE)));
        // Return a Forest you control to its owner's hand: Untap target creature.
        // Activate only once each turn.
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        ReturnPermanentToHandCost.youControl(
                                new PermanentHasSubtypePredicate(CardSubtype.FOREST), "Forest you control"),
                        new UntapPermanentsEffect(Subjects.target())),
                "Return a Forest you control to its owner's hand: Untap target creature. "
                        + "Activate only once each turn.",
                TargetFilters.creature(),
                null,
                1,
                null));
    }
}
