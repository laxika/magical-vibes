package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.IncreaseSpellCostEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "WAR", collectorNumber = "229")
@CardRegistration(set = "SLD", collectorNumber = "529")
public class DovinHandOfControl extends Card {

    public DovinHandOfControl() {
        addStaticEffect(new IncreaseSpellCostEffect(
                new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.ARTIFACT),
                        new CardTypePredicate(CardType.INSTANT),
                        new CardTypePredicate(CardType.SORCERY)
                )),
                1, CostModificationScope.OPPONENT));

        addActivatedAbility(new ActivatedAbility(
                -1,
                List.of(PreventDamageEffect.allToTargetCreatures()
                                .targeting(TargetPredicates.permanent()).lasting(Duration.UNTIL_YOUR_NEXT_TURN),
                        PreventDamageEffect.allByTargetCreatures()
                                .targeting(TargetPredicates.permanent()).lasting(Duration.UNTIL_YOUR_NEXT_TURN)),
                "−1: Until your next turn, prevent all damage that would be dealt to and dealt by target permanent an opponent controls.",
                new PermanentPredicateTargetFilter(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate())
                        )),
                        "Target must be a permanent an opponent controls"
                )
        ));
    }
}
