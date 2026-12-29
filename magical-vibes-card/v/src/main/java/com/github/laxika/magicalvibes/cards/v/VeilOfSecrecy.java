package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MakeCreatureUnblockableEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SpliceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "BOK", collectorNumber = "59")
public class VeilOfSecrecy extends Card {

    public VeilOfSecrecy() {
        target(TargetFilters.creature())
                .addSpellEffect(new GrantKeywordEffect(Keyword.SHROUD, Subjects.target()))
                .addSpellEffect(new MakeCreatureUnblockableEffect());
        // Splice onto Arcane—Return a blue creature you control to its owner's hand.
        addStaticEffect(new SpliceEffect(CardSubtype.ARCANE, List.of(ReturnPermanentToHandCost.youControl(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(), new PermanentColorInPredicate(Set.of(CardColor.BLUE)))),
                "blue creature you control"))));
    }
}
