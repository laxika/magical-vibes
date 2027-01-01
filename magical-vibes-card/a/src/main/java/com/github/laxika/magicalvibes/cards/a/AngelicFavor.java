package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.SpellCastTimingRestriction;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "NEM", collectorNumber = "1")
public class AngelicFavor extends Card {

    public AngelicFavor() {
        setSpellCastTimingRestriction(SpellCastTimingRestriction.COMBAT);
        addCastingOption(new AlternateHandCast(
                List.of(new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate()).withDescription("creature")),
                new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.PLAINS)),
                false));
        addSpellEffect(CreateTokenEffect.creature("Angel", 4, 4, CardColor.WHITE, CardSubtype.ANGEL)
                .withKeywords(Keyword.FLYING).exiledAtNextEndStep());
    }
}
