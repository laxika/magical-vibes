package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.EyeForAnEyeEffect;

@CardRegistration(set = "5ED", collectorNumber = "30")
@CardRegistration(set = "4ED", collectorNumber = "25")
@CardRegistration(set = "SUM", collectorNumber = "18")
@CardRegistration(set = "3ED", collectorNumber = "18")
@CardRegistration(set = "ME4", collectorNumber = "12")
@CardRegistration(set = "ARN", collectorNumber = "4")
public class EyeForAnEye extends Card {

    public EyeForAnEye() {
        addSpellEffect(ChooseDamageSourceEffect.any());
        addSpellEffect(new EyeForAnEyeEffect());
    }
}
