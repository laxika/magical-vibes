package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

import java.util.List;

@CardRegistration(set = "6ED", collectorNumber = "274")
@CardRegistration(set = "5ED", collectorNumber = "349")
@CardRegistration(set = "CHR", collectorNumber = "92")
@CardRegistration(set = "ATQ", collectorNumber = "38")
@CardRegistration(set = "EMA", collectorNumber = "218")
@CardRegistration(set = "SLD", collectorNumber = "1679")
@CardRegistration(set = "SLD", collectorNumber = "1442")
@CardRegistration(set = "BRR", collectorNumber = "4")
@CardRegistration(set = "SLZ", collectorNumber = "95")
@CardRegistration(set = "SLZ", collectorNumber = "216")
@CardRegistration(set = "SLZ", collectorNumber = "337")
@CardRegistration(set = "ME4", collectorNumber = "181")
@CardRegistration(set = "CMM", collectorNumber = "368")
public class AshnodsAltar extends Card {

    public AshnodsAltar() {
        // Sacrifice a creature: Add {C}{C}.
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(SacrificePermanentCost.creature(), new AwardManaEffect(ManaColor.COLORLESS, 2)),
                "Sacrifice a creature: Add {C}{C}."
        ));
    }
}
