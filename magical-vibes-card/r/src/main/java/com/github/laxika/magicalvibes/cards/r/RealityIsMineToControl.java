package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CopyTriggeringSpellEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DSC", collectorNumber = "354")
public class RealityIsMineToControl extends Card {

    public RealityIsMineToControl() {
        // A scheme's SacrificeSelfEffect is its abandon (CR 701.33b); a second trigger finds it face down and copies
        // nothing.
        addTrigger(Triggers.youCastSpell().anySpell(), new MayEffect(
                SequenceEffect.of(
                        new SacrificeSelfEffect(),
                        new ConditionalEffect(HappenedThisWay.abandoned(),
                                new CopyTriggeringSpellEffect().permanentSpellCopiesAreTokens())),
                "Abandon this scheme and copy that spell?"));
    }
}
