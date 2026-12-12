package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantChosenKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

/** Hungering Puppetbeast (FRA 107). */
@CardRegistration(set = "FRA", collectorNumber = "107")
public class HungeringPuppetbeast extends Card {

    public HungeringPuppetbeast() {
        // When this creature enters, create a Heartwood token.
        addTrigger(Triggers.enters(ObjectRelation.THIS), CreateTokenEffect.ofHeartwoodToken(1));
        // {1}, Sacrifice another artifact: Put a +1/+1 counter on this creature.
        // It gains your choice of trample, hexproof, or haste until end of turn.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(
                        new SacrificePermanentCost(new PermanentIsArtifactPredicate(), "Sacrifice another artifact"),
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE),
                        new GrantChosenKeywordEffect(
                                List.of(Keyword.TRAMPLE, Keyword.HEXPROOF, Keyword.HASTE),
                                Subjects.source())
                ),
                "{1}, Sacrifice another artifact: Put a +1/+1 counter on this creature. It gains your choice of trample, hexproof, or haste until end of turn."
        ));
    }
}
