package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "FRF", collectorNumber = "54")
public class SupplantForm extends Card {

    public SupplantForm() {
        target(TargetFilters.creature())
                .addSpellEffect(ReturnToHandEffect.target())
                .addSpellEffect(CreateTokenCopyOfTargetPermanentEffect.ofTarget());
    }
}
