package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject.OtherPermanentsSharing;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "SOI", collectorNumber = "12")
@CardRegistration(set = "HA4", collectorNumber = "2")
@CardRegistration(set = "SIR", collectorNumber = "23")
@CardRegistration(set = "NCC", collectorNumber = "196")
public class DeclarationInStone extends Card {

    public DeclarationInStone() {
        target(TargetFilters.creature())
                .addSpellEffect(new ExileTargetPermanentEffect(Subjects.allOf(
                        Subjects.target(),
                        Subjects.othersItsControllerControlsSharing(Subjects.target(),
                                OtherPermanentsSharing.SharedQuality.NAME, new PermanentIsCreaturePredicate()))))
                // "That player investigates for each nontoken creature exiled this way", each judged as it last
                // existed on the battlefield.
                .addSpellEffect(CreateTokenEffect.ofClueToken(new AmountThisWay(StepKind.EXILE)
                                .matching(new PermanentNotPredicate(new PermanentIsTokenPredicate())))
                        .forController(Subjects.controllerOf(Subjects.target())));
    }
}
