package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.condition.CardDiscardedThisTurn;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "SPM", collectorNumber = "27")
@CardRegistration(set = "OM1", collectorNumber = "46")
@CardRegistration(set = "MSC", collectorNumber = "148")
public class ChameleonMasterOfDisguise extends Card {

    public ChameleonMasterOfDisguise() {
        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentControlledBySourceControllerPredicate()
                )), "creature you control")
                .except(CopyExceptions.named("Chameleon, Master of Disguise")));
        addCastingOption(new GraveyardCast(
                null, "{2}{U}", List.of(), new CardDiscardedThisTurn()));
    }
}
