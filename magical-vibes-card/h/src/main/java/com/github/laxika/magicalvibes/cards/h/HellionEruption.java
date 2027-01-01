package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "ROE", collectorNumber = "151")
@CardRegistration(set = "PC2", collectorNumber = "45")
@CardRegistration(set = "PCA", collectorNumber = "45")
@CardRegistration(set = "DDP", collectorNumber = "61")
public class HellionEruption extends Card {

    public HellionEruption() {
        var creature = new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate()));
        addSpellEffect(new SacrificePermanentsEffect(
                new PermanentCount(creature, CountScope.CONTROLLER), creature, Subjects.you()));
        addSpellEffect(CreateTokenEffect.creature("Hellion", 4, 4, CardColor.RED, CardSubtype.HELLION)
                .withAmount(new AmountThisWay(StepKind.SACRIFICE)));
    }
}
