package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryNotPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTruePredicate;

@CardRegistration(set = "FRA", collectorNumber = "126")
public class ClashOfElements extends Card {

    public ClashOfElements() {
        // Choose target nonland permanent. Its owner may put it on top of their library. If they do, this deals
        // 2 damage to them. If they didn't put the card on top of their library, they put it on the bottom.
        addSpellEffect(PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffect.ifPutOnTop(
                new PermanentNotPredicate(new PermanentIsLandPredicate()),
                new StackEntryNotPredicate(new StackEntryTruePredicate()),
                DealDamageEffect.to(Subjects.ownerOf(Subjects.target()), 2)));
    }
}
