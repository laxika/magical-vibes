package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;

@CardRegistration(set = "GTC", collectorNumber = "169")
@CardRegistration(set = "GK2", collectorNumber = "92")
@CardRegistration(set = "EA3", collectorNumber = "12")
public class GruulCharm extends Card {

    public GruulCharm() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Creatures without flying can't block this turn",
                        GrantStaticEffectToPlayerEffect.untilEndOfTurn(new CantBlockEffect(Subjects.controlledBy(
                                Subjects.eachPlayer(),
                                new PermanentNotPredicate(new PermanentHasKeywordPredicate(Keyword.FLYING)))))
                ),
                new ChooseOneEffect.ChooseOneOption(
                        "Gain control of all permanents you own",
                        GainControlOfTargetEffect.of(Subjects.ownedBy(Subjects.you(), new PermanentTruePredicate()),
                                Duration.PERMANENT)
                ),
                new ChooseOneEffect.ChooseOneOption(
                        "Gruul Charm deals 3 damage to each creature with flying",
                        DealDamageEffect.toEachCreature(3, new PermanentHasKeywordPredicate(Keyword.FLYING))
                )
        )));
    }
}
