package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.effect.ChooseColorAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "JUD", collectorNumber = "18")
@CardRegistration(set = "C19", collectorNumber = "69")
public class PrismaticStrands extends Card {

    public PrismaticStrands() {
        addSpellEffect(new ChooseColorAtResolutionEffect());
        addSpellEffect(PreventDamageEffect.toEveryone().fromSourcesOfChosenColor());
        addCastingOption(new FlashbackCast(List.of(
                new TapMultiplePermanentsCost(1, new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentColorInPredicate(Set.of(CardColor.WHITE))
                ))).withDescription("white creature")
        )));
    }
}
