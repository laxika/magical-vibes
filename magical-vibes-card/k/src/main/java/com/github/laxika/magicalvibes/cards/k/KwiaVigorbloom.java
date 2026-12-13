package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "140")
public class KwiaVigorbloom extends Card {

    public KwiaVigorbloom() {
        // Ward {2}
        addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(), UnlessPaysEffect.counterUnlessPays(2));

        // Whenever you gain life, create a colorless artifact token named Lotus with
        // "{T}, Sacrifice this token: Add three mana of any one color." This ability triggers only once each turn.
        addTrigger(Triggers.youGainLife(),
                TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE_EACH_TURN),
                CreateTokenEffect.ofArtifactToken(
                        1,
                        "Lotus",
                        List.of(),
                        List.of(new ActivatedAbility(
                                true,
                                null,
                                List.of(new SacrificeSelfCost(), new AwardAnyColorManaEffect(3)),
                                "{T}, Sacrifice this token: Add three mana of any one color."))));
    }
}
