package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardMayPlayThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnExiledCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardHasSuspendPredicate;

import java.util.List;

@CardRegistration(set = "WHO", collectorNumber = "83")
@CardRegistration(set = "WHO", collectorNumber = "383")
@CardRegistration(set = "WHO", collectorNumber = "688")
@CardRegistration(set = "WHO", collectorNumber = "974")
public class EcstaticBeauty extends Card {

    public EcstaticBeauty() {
        addSpellEffect(new ExileTopCardMayPlayThisTurnEffect(3, false));
        addSpellEffect(new PutCounterOnExiledCardsEffect(
                Subjects.cardsThisWay(StepKind.EXILE, new CardHasSuspendPredicate()), CounterType.TIME, 4));

        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(
                false,
                "{R}",
                List.of(),
                "Suspend 4—{R}",
                ActivationTimingRestriction.SORCERY_SPEED
        ).withSuspendsSourceFromHand(4));
    }
}
