package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "CMD", collectorNumber = "103")
@CardRegistration(set = "MIC", collectorNumber = "129")
@CardRegistration(set = "SCD", collectorNumber = "110")
@CardRegistration(set = "FDC", collectorNumber = "127")
@CardRegistration(set = "CMA", collectorNumber = "69")
@CardRegistration(set = "CM2", collectorNumber = "79")
public class SyphonFlesh extends Card {

    public SyphonFlesh() {
        addSpellEffect(new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.eachOpponent()));
        addSpellEffect(new CreateTokenEffect(new AmountThisWay(StepKind.SACRIFICE), "Zombie", 2, 2, CardColor.BLACK,
                List.of(CardSubtype.ZOMBIE), Set.of(), Set.of()));
    }
}
