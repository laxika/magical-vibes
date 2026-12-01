package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SUM", collectorNumber = "104")
@CardRegistration(set = "LEB", collectorNumber = "104")
@CardRegistration(set = "3ED", collectorNumber = "104")
@CardRegistration(set = "ME4", collectorNumber = "76")
@CardRegistration(set = "2ED", collectorNumber = "104")
@CardRegistration(set = "LEA", collectorNumber = "103")
public class DemonicHordes extends Card {

    public DemonicHordes() {
        // {T}: Destroy target land.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new DestroyTargetPermanentEffect()),
                "{T}: Destroy target land.",
                TargetFilters.land()
        ));

        // At the beginning of your upkeep, unless you pay {B}{B}{B}, tap this creature and
        // sacrifice a land of an opponent's choice.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), UnlessPaysEffect.unlessYouPay("{B}{B}{B}", SequenceEffect.of(
                new TapPermanentsEffect(Subjects.source()),
                ChoosePlayerEffect.opponent(),
                ChoosePermanentsEffect.exactly(1,
                                Subjects.controlledBy(Subjects.you(), new PermanentIsLandPredicate()),
                                "a land for its controller to sacrifice")
                        .chosenBy(Subjects.playersThisWay(StepKind.CHOOSE))
                        .toBeSacrificedBy(Subjects.you()),
                new SacrificeSelfEffect(Subjects.thisWay(StepKind.CHOOSE), Subjects.you()))));
    }
}
