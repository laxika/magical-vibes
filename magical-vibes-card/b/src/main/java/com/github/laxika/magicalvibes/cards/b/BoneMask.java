package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "MIR", collectorNumber = "295")
public class BoneMask extends Card {

    public BoneMask() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                ChooseDamageSourceEffect.any().andPrevent(PreventDamageEffect.toYou().onlyNextTime()
                        .andThen(ExileTopCardOfOwnLibraryEffect.of(Subjects.you(), new EventValue()))),
                "The next time a source of your choice would deal damage to you this turn, prevent that damage. "
                        + "Exile cards from the top of your library equal to the damage prevented this way."
        ));
    }
}
