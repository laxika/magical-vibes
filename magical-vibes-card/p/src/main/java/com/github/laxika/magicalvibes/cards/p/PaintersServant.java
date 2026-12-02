package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseColorOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "SHM", collectorNumber = "257")
@CardRegistration(set = "MPS", collectorNumber = "20")
@CardRegistration(set = "SPG", collectorNumber = "147")
public class PaintersServant extends Card {

    public PaintersServant() {
        // As this creature enters, choose a color.
        addStaticEffect(new ChooseColorOnEnterEffect());
        // All cards that aren't on the battlefield, spells, and permanents are the chosen color in addition to their
        // other colors.
        addStaticEffect(new GrantColorEffect(null, Subjects.allPermanents(), false, null, true,
                Subjects.allCardsOutsideTheBattlefield()));
    }
}
