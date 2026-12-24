package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import java.util.Set;

@CardRegistration(set = "VIS", collectorNumber = "7")
@CardRegistration(set = "TSB", collectorNumber = "9")
public class HonorablePassage extends Card {

    public HonorablePassage() {
        // The next time a source of your choice would deal damage to any target this turn, prevent
        // that damage. If damage from a red source is prevented this way, Honorable Passage deals
        // that much damage to the source's controller.
        ChooseDamageSourceEffect.any().andPrevent(PreventDamageEffect.toEveryone().onlyNextTime()
                .andThen(PreventionRider.of(DealDamageEffect.to(Subjects.triggeringPlayer(), new EventValue()))
                        .ifFrom(new PermanentColorInPredicate(Set.of(CardColor.RED)))))
                .forEach(this::addSpellEffect);
    }
}
