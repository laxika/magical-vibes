package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.EnergyCountersEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "M3C", collectorNumber = "56")
@CardRegistration(set = "M3C", collectorNumber = "108")
public class FiligreeRacer extends Card {

    public FiligreeRacer() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EnergyCountersEffect(4));
        addTrigger(Triggers.attacks(), UnlessPaysEffect.youMayPay(new PayEnergyCost(2),
                new QueueReflexiveAbilityEffect(GrantAbilityToGraveyardCardsEffect.granting(
                        GrantedCardAbilityEffect.Ability.JUMP_START, Subjects.targetCard(
                                CardPredicateUtils.instantOrSorcery(), GraveyardSearchScope.CONTROLLERS_GRAVEYARD)))));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(new CrewCost(1), AnimatePermanentsEffect.crew()),
                "Crew 1"
        ));
    }
}
