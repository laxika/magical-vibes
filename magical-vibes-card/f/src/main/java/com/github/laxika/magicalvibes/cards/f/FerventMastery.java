package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.CastForAlternateCost;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;

import java.util.List;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "STX", collectorNumber = "101")
public class FerventMastery extends Card {

    public FerventMastery() {
        addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{2}{R}{R}"))));
        addSpellEffect(new ConditionalEffect(new CastForAlternateCost(), SequenceEffect.of(
                ChoosePlayerEffect.opponent(),
                DiscardAnyNumberEffect.by(Subjects.playersThisWay(StepKind.CHOOSE)),
                new DrawCardEffect(new AmountThisWay(StepKind.DISCARD), Subjects.playersThisWay(StepKind.CHOOSE)))));
        addSpellEffect(SearchLibraryEffect.upToCountToHand(new Fixed(3)));
        addSpellEffect(new DiscardEffect(3, Subjects.you(), true));
    }
}
