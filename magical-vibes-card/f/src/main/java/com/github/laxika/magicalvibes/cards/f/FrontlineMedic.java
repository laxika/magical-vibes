package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasXInManaCostPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "GTC", collectorNumber = "12")
@CardRegistration(set = "LTC", collectorNumber = "169")
@CardRegistration(set = "C20", collectorNumber = "89")
public class FrontlineMedic extends Card {

    public FrontlineMedic() {
        addTrigger(Triggers.attacks(),
                TriggerOptions.DEFAULT.withEventCondition(Conditions.attackersAtLeast(3)),
                new GrantKeywordEffect(Keyword.INDESTRUCTIBLE, Subjects.creaturesYouControl()));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(new SacrificeSelfCost(), UnlessPaysEffect.counterUnlessPays(3)),
                "Sacrifice Frontline Medic: Counter target spell with {X} in its mana cost unless its controller pays {3}.",
                new StackEntryPredicateTargetFilter(
                        new StackEntryHasXInManaCostPredicate(),
                        "Target spell must have {X} in its mana cost."
                )
        ));
    }
}
