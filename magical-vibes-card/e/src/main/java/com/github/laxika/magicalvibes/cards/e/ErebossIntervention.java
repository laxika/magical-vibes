package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "THB", collectorNumber = "94")
@CardRegistration(set = "THB", collectorNumber = "313")
public class ErebossIntervention extends Card {

    public ErebossIntervention() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Target creature gets -X/-X until end of turn. You gain X life",
                        List.of(
                                BoostEffect.target(new Scaled(new XValue(), -1),
                                        new Scaled(new XValue(), -1)),
                                new GainLifeEffect(new XValue())
                        ),
                        TargetFilters.creature()),
                new ChooseOneEffect.ChooseOneOption(
                        "Exile up to twice X target cards from graveyards",
                        ExileCardsEffect.cards(
                                Subjects.targetGraveyardCards(null,
                                        GraveyardSearchScope.ALL_GRAVEYARDS, new Scaled(new XValue(), 2))))
        )));
    }
}
