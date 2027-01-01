package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "WOC", collectorNumber = "16")
@CardRegistration(set = "WOC", collectorNumber = "52")
public class TegwyllsScouring extends Card {

    public TegwyllsScouring() {
        addCastingOption(new AlternateHandCast("{4}{B}{B}", List.of(
                new TapMultiplePermanentsCost(3, new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentHasKeywordPredicate(Keyword.FLYING))))
                        .withDescription("creatures with flying")), null, true));

        addSpellEffect(DestroyTargetPermanentEffect.all(new PermanentIsCreaturePredicate()));
        addSpellEffect(
                CreateTokenEffect.creature("Faerie Rogue", 1, 1, CardColor.BLACK, CardSubtype.FAERIE, CardSubtype.ROGUE)
                        .withAmount(3).withKeywords(Keyword.FLYING));
    }
}
