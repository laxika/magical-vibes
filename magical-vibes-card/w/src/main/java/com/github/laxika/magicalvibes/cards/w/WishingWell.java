package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

import java.util.List;

@CardRegistration(set = "BLB", collectorNumber = "81")
public class WishingWell extends Card {

    public WishingWell() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(PutCountersEffect.onSelf(CounterType.COIN),
                        new ConditionalEffect(new HappenedThisWay(StepKind.PUT_COUNTERS),
                                new QueueReflexiveAbilityEffect(CastCardEffect.of(Subjects.targetCard(
                                                new CardAllOfPredicate(List.of(CardPredicateUtils.instantOrSorcery(),
                                                        new CardManaValueEqualsSourceCountersPredicate(CounterType.COIN))),
                                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                                        .withoutPayingItsManaCost()
                                        .exilingInsteadOfGraveyard()))),
                "{T}: Put a coin counter on Wishing Well. When you do, you may cast target instant or sorcery "
                        + "card with mana value equal to the number of coin counters on Wishing Well from your "
                        + "graveyard without paying its mana cost. If that spell would be put into your graveyard, "
                        + "exile it instead.",
                ActivationTimingRestriction.SORCERY_SPEED));
    }
}
