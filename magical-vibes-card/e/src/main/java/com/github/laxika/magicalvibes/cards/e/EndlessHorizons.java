package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "EVE", collectorNumber = "4")
public class EndlessHorizons extends Card {

    public EndlessHorizons() {
        // When this enchantment enters, search your library for any number of Plains cards, exile them, then shuffle.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                SearchLibraryEffect.anyNumberExiledWithSource(new CardSubtypePredicate(CardSubtype.PLAINS)));
        // At the beginning of your upkeep, you may put a card you own exiled with this enchantment into your hand.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                new MayEffect(PutCardsIntoHandEffect.oneOf(Subjects.exiledWithSource(Subjects.you())),
                        "Put a card exiled with Endless Horizons into your hand?"));
    }
}
