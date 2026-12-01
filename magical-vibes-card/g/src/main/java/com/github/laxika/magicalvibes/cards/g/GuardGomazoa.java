package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "ROE", collectorNumber = "70")
@CardRegistration(set = "PC2", collectorNumber = "17")
@CardRegistration(set = "PCA", collectorNumber = "17")
@CardRegistration(set = "C13", collectorNumber = "45")
@CardRegistration(set = "CMD", collectorNumber = "49")
public class GuardGomazoa extends Card {

    public GuardGomazoa() {
        // "Prevent all combat damage that would be dealt to this creature."
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.source()).combatOnly());
    }
}
