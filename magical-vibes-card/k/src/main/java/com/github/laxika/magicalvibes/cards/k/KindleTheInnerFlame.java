package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "ECL", collectorNumber = "147")
public class KindleTheInnerFlame extends Card {

    public KindleTheInnerFlame() {
        target(TargetFilters.creatureYouControl())
                .addSpellEffect(CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                        .except(CopyExceptions.withKeywords(Keyword.HASTE)
                        .alsoWithAbilities(new TriggeredAbility(Triggers.endStep(ActivePlayer.ANY), new SacrificeSelfEffect()))));
        addCastingOption(new FlashbackCast("{1}{R}"));
        addCastingCost(new BeholdCost(CardSubtype.ELEMENTAL, 3));
    }
}
