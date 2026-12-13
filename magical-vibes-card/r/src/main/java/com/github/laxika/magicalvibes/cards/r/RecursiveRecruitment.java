package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Divided;
import com.github.laxika.magicalvibes.model.condition.CastFromZone;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "147")
public class RecursiveRecruitment extends Card {

    public RecursiveRecruitment() {
        // Create two 2/2 colorless Wizard Soldier creature tokens named Cadet.
        addSpellEffect(new CreateTokenEffect(2, "Cadet", 2, 2, null,
                List.of(CardSubtype.WIZARD, CardSubtype.SOLDIER), Set.of(), Set.of()));
        // If this spell was cast from a graveyard, put a +1/+1 counter on each of them
        // for every three cards in your graveyard.
        addSpellEffect(new ConditionalEffect(new CastFromZone(Zone.GRAVEYARD),
                new PutCountersEffect(Subjects.createdThisResolution(), CounterType.PLUS_ONE_PLUS_ONE,
                        new Divided(new CardsInGraveyard(null, CountScope.CONTROLLER), 3))));

        // Flashback {6}{U}{B}
        addCastingOption(new FlashbackCast("{6}{U}{B}"));
    }
}
