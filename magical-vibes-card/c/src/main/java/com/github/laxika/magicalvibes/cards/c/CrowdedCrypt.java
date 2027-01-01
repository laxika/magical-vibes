package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MIC", collectorNumber = "17")
@CardRegistration(set = "MIC", collectorNumber = "55")
@CardRegistration(set = "DRC", collectorNumber = "88")
public class CrowdedCrypt extends Card {

    public CrowdedCrypt() {
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.BLACK));

        addTrigger(Triggers.creatureDies(ObjectRelation.YOU_CONTROL),
                PutCountersEffect.onSelf(CounterType.CORPSE));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{4}{B}{B}",
                List.of(
                        new SacrificeSelfCost(),
                        CreateTokenEffect.creature("Zombie", 2, 2, CardColor.BLACK, CardSubtype.ZOMBIE)
                                .withAmount(new CountersOnSource(CounterType.CORPSE)).withKeywords(Keyword.DECAYED)
                                .withAbilities(List.of(StaticAbility.of(new CantBlockEffect())))),
                "{4}{B}{B}, {T}, Sacrifice this artifact: Create a 2/2 black Zombie creature token with decayed for each corpse counter on this artifact."));
    }
}
