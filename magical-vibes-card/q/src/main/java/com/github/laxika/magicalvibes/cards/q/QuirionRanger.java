package com.github.laxika.magicalvibes.cards.q;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "VIS", collectorNumber = "117")
@CardRegistration(set = "MH2", collectorNumber = "285")
public class QuirionRanger extends Card {

    public QuirionRanger() {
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
