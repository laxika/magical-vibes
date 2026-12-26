package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CounteredSpellDestination;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;

@CardRegistration(set = "THB", collectorNumber = "81")
@CardRegistration(set = "STA", collectorNumber = "23")
public class WhirlwindDenial extends Card {

    public WhirlwindDenial() {
        // For each spell and ability your opponents control, counter it unless its controller pays {4}.
        PermanentSubject theirs = Subjects.spellsAndAbilitiesControlledBy(Subjects.eachOpponent());
        addSpellEffect(UnlessPaysEffect.forEach(theirs, Subjects.controllerOf(theirs), new PayManaCost("{4}"),
                unpaid -> new CounterSpellEffect(CounteredSpellDestination.GRAVEYARD, unpaid)));
    }
}
