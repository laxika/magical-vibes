package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "C14", collectorNumber = "40")
@CardRegistration(set = "CM2", collectorNumber = "126")
public class VolcanicOffering extends Card {

    public VolcanicOffering() {
        PermanentAllOfPredicate nonbasicLand = new PermanentAllOfPredicate(List.of(
                new PermanentIsLandPredicate(),
                new PermanentNotPredicate(new PermanentHasSupertypePredicate(CardSupertype.BASIC)),
                new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate())
        ));
        PermanentAllOfPredicate opposingCreature = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate())
        ));

        DestroyTargetPermanentEffect destroy = new DestroyTargetPermanentEffect();
        target(new PermanentPredicateTargetFilter(nonbasicLand,
                "Target must be a nonbasic land you don't control"))
                .addSpellEffect(destroy);
        target(new PermanentPredicateTargetFilter(nonbasicLand,
                "Target must be a nonbasic land you don't control"))
                .bindEffect(destroy);
        DealDamageEffect firstCreatureDamage = DealDamageEffect.toTargetCreature(7);
        DealDamageEffect secondCreatureDamage = DealDamageEffect.toTargetCreature(7);
        target(new PermanentPredicateTargetFilter(opposingCreature,
                "Target must be a creature you don't control"))
                .bindEffect(firstCreatureDamage);
        target(new PermanentPredicateTargetFilter(opposingCreature,
                "Target must be a creature you don't control"))
                .bindEffect(secondCreatureDamage);
        addSimultaneousSpellEffects(firstCreatureDamage, secondCreatureDamage);

        setAllowSharedTargets(true);
        setOpponentChosenSpellTargetIndices(List.of(1, 3));
    }
}
