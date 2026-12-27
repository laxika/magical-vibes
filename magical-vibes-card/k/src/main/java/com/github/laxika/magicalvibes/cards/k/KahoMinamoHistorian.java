package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.MayCastCardExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOK", collectorNumber = "41")
@CardRegistration(set = "CMM", collectorNumber = "101")
public class KahoMinamoHistorian extends Card {

    public KahoMinamoHistorian() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new SearchLibraryEffect(new Fixed(3), new CardTypePredicate(CardType.INSTANT),
                        LibrarySearchDestination.EXILE_WITH_SOURCE));

        addActivatedAbility(new ActivatedAbility(true, "{X}",
                List.of(new MayCastCardExiledWithSourceEffect(new XValue())),
                "{X}, {T}: You may cast a spell with mana value X from among cards exiled with Kaho "
                        + "without paying its mana cost."));
    }
}
