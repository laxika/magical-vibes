package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "OTJ", collectorNumber = "133")
public class MagdaTheHoardmaster extends Card {

    public MagdaTheHoardmaster() {
        addTrigger(Triggers.youCommitCrime(),
                TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE_EACH_TURN),
                CreateTokenEffect.ofTreasureToken(1).tapped());

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        SacrificePermanentCost.of(3,
                                new PermanentHasSubtypePredicate(CardSubtype.TREASURE)),
                        CreateTokenEffect.creature("Scorpion Dragon", 4, 4, CardColor.RED,
                                CardSubtype.SCORPION, CardSubtype.DRAGON)
                                .withKeywords(Keyword.FLYING, Keyword.HASTE)
                ),
                "Sacrifice three Treasures: Create a 4/4 red Scorpion Dragon creature token with flying and haste. "
                        + "Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }
}
