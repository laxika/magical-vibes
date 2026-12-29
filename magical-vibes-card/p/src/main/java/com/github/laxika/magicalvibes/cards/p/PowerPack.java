package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MSC", collectorNumber = "90")
@CardRegistration(set = "MSC", collectorNumber = "411")
public class PowerPack extends Card {

    public PowerPack() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(), SequenceEffect.of(
                ExileCardsEffect.cards(Subjects.targetCard(CardPredicateUtils.instantOrSorcery(),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                        .chosenAtRandom(),
                RegisterDelayedStepTriggerEffect.aboutExiled(Triggers.upkeep(ActivePlayer.YOU),
                        CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE))
                                .withoutPayingItsManaCost()
                                .exilingInsteadOfGraveyard())));
    }
}
