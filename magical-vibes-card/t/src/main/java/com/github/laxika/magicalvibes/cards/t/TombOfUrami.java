package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

import java.util.List;

@CardRegistration(set = "SOK", collectorNumber = "165")
public class TombOfUrami extends Card {

    public TombOfUrami() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new AwardManaEffect(ManaColor.BLACK),
                        new ConditionalEffect(
                                Conditions.controlsAtMost(0, new PermanentHasSubtypePredicate(CardSubtype.OGRE)),
                                DealDamageEffect.to(Subjects.you(), 1))
                ),
                "{T}: Add {B}. Tomb of Urami deals 1 damage to you if you don't control an Ogre."
        ));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}{B}{B}",
                List.of(
                        SacrificePermanentCost.all(new PermanentIsLandPredicate()),
                        CreateTokenEffect.creature("Urami", 5, 5, CardColor.BLACK,
                                CardSubtype.DEMON, CardSubtype.SPIRIT)
                                .legendary().withKeywords(Keyword.FLYING)
                ),
                "{2}{B}{B}, {T}, Sacrifice all lands you control: Create Urami, a legendary 5/5 black Demon Spirit creature token with flying."
        ));
    }
}
