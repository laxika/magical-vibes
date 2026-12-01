package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Divided;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;

@CardRegistration(set = "9ED", collectorNumber = "109")
@CardRegistration(set = "10E", collectorNumber = "119")
@CardRegistration(set = "M10", collectorNumber = "77")
@CardRegistration(set = "M11", collectorNumber = "77")
@CardRegistration(set = "M14", collectorNumber = "77")
@CardRegistration(set = "ODY", collectorNumber = "110")
@CardRegistration(set = "MAR", collectorNumber = "15")
@CardRegistration(set = "OMB", collectorNumber = "15")
public class Traumatize extends Card {

    public Traumatize() {
        addSpellEffect(new MillEffect(
                new Divided(new CardsInLibrary(CountScope.TARGET_PLAYER), 2), Subjects.targetPlayer()));
    }
}
