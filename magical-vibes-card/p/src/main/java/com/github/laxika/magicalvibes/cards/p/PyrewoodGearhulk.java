package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.DamageCantBePreventedEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "DFT", collectorNumber = "216")
public class PyrewoodGearhulk extends Card {

    public PyrewoodGearhulk() {
        var otherCreatures = new PermanentNotPredicate(new PermanentIsSourceCardPredicate());

        // Other creatures you control get +2/+2 and gain vigilance and menace until end of turn.

        // Damage can't be prevented this turn.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                BoostEffect.creaturesYouControl(2, 2, otherCreatures),
                new GrantKeywordEffect(
                Set.of(Keyword.VIGILANCE, Keyword.MENACE), Subjects.otherCreaturesYouControl(), otherCreatures),
                GrantStaticEffectToPlayerEffect.untilEndOfTurn(new DamageCantBePreventedEffect()));
    }
}
