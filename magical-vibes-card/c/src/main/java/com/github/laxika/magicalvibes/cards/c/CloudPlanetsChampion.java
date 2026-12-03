package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.condition.Equipped;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilityKind;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.ModifyCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import java.util.List;
import java.util.Set;

@CardRegistration(set = "FIN", collectorNumber = "482")
@CardRegistration(set = "FIN", collectorNumber = "552")
public class CloudPlanetsChampion extends Card {

    public CloudPlanetsChampion() {
        addStaticEffect(new ConditionalEffect(
                new AllConditions(List.of(new ControllerTurn(), new Equipped())),
                new GrantKeywordEffect(Set.of(Keyword.DOUBLE_STRIKE, Keyword.INDESTRUCTIBLE), Subjects.source())));
        addStaticEffect(ModifyCostForTargetingEffect.abilitiesTargeting(
                TargetPredicates.permanents(new PermanentIsSourcePermanentPredicate()), ActivatedAbilityKind.EQUIP, -2,
                CostModificationScope.SELF));
    }
}
