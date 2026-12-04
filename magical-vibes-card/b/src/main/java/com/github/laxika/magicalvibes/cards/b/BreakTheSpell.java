package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "5")
public class BreakTheSpell extends Card {

    public BreakTheSpell() {
        // "If a permanent you controlled or a token was destroyed this way": destroyed, wherever a replacement put it;
        // the destroy step records the controller it had as it was destroyed.
        target(TargetFilters.enchantment())
                .addSpellEffect(new DestroyTargetPermanentEffect())
                .addSpellEffect(new ConditionalEffect(
                        new AnyOf(List.of(
                                HappenedThisWay.toAPlayer(StepKind.DESTROY, PlayerRelation.SELF),
                                HappenedThisWay.toA(StepKind.DESTROY, new PermanentIsTokenPredicate()))),
                        new DrawCardEffect()));
    }
}
