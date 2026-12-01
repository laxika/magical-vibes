package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnSourceCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;

import java.util.List;

@CardRegistration(set = "SHM", collectorNumber = "110")
@CardRegistration(set = "UMA", collectorNumber = "162")
@CardRegistration(set = "2X2", collectorNumber = "143")
@CardRegistration(set = "SPG", collectorNumber = "138")
@CardRegistration(set = "ECC", collectorNumber = "104")
@CardRegistration(set = "NCC", collectorNumber = "286")
public class DevotedDruid extends Card {

    public DevotedDruid() {
        addActivatedAbility(new ActivatedAbility(false, null,
                List.of(new PutCounterOnSourceCost(CounterType.MINUS_ONE_MINUS_ONE), new UntapPermanentsEffect(Subjects.source())),
                "Put a -1/-1 counter on this creature: Untap this creature."));
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.GREEN));
    }
}
