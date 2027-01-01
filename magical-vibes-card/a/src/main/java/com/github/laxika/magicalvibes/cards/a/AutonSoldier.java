package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "WHO", collectorNumber = "36")
@CardRegistration(set = "WHO", collectorNumber = "353")
@CardRegistration(set = "WHO", collectorNumber = "641")
@CardRegistration(set = "WHO", collectorNumber = "944")
public class AutonSoldier extends Card {

    public AutonSoldier() {
        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentIsCreaturePredicate(), "creature")
                .except(CopyExceptions.stillA(CardType.ARTIFACT).alsoNotLegendary()
                        .alsoWithAbilities(new TriggeredAbility(Triggers.attacks(),
                                CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect.myriad()))));
    }
}
