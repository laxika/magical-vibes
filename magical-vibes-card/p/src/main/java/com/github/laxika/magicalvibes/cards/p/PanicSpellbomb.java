package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOM", collectorNumber = "191")
@CardRegistration(set = "C14", collectorNumber = "259")
@CardRegistration(set = "CM2", collectorNumber = "208")
public class PanicSpellbomb extends Card {

    public PanicSpellbomb() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new SacrificeSelfCost(), ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(),
                        Subjects.target())),
                "{T}, Sacrifice Panic Spellbomb: Target creature can't block this turn.",
                TargetFilters.creature()
        ));

        addTrigger(Triggers.dies(ObjectRelation.THIS), UnlessPaysEffect.youMayPay("{R}", new DrawCardEffect(1))
                .withPrompt("Pay {R} to draw a card?"));
    }
}
