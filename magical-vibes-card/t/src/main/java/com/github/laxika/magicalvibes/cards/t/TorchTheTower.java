package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "153")
@CardRegistration(set = "WOE", collectorNumber = "378")
public class TorchTheTower extends Card {

    public TorchTheTower() {
        addStaticEffect(KickerEffect.bargain());

        var creatureOrPlaneswalker = new PermanentAnyOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentIsPlaneswalkerPredicate()
        ));
        target(new PermanentPredicateTargetFilter(
                creatureOrPlaneswalker, "Target must be a creature or planeswalker"))
                .addSpellEffect(new ConditionalReplacementEffect(
                        new Kicked(),
                        DealDamageEffect.toTargetCreatureOrPlaneswalker(new Fixed(2)).exilingPermanentsDealtDamage(),
                        DealDamageEffect.toTargetCreatureOrPlaneswalker(new Fixed(3)).exilingPermanentsDealtDamage()
                ));
        addSpellEffect(new ConditionalEffect(new Kicked(), new ScryEffect(1)));
    }
}
