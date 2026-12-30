package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.l.LocthwainScorn;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "WOE", collectorNumber = "115")
@CardRegistration(set = "WOE", collectorNumber = "281")
@CardRegistration(set = "SLD", collectorNumber = "2129")
public class VirtueOfPersistence extends Card {

    public VirtueOfPersistence() {
        setBackFaceCard(new LocthwainScorn());
        addCastingOption(new AdventureCast("{1}{B}"));
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), PutCardsOntoBattlefieldEffect.targetFromAGraveyard(
                new CardTypePredicate(CardType.CREATURE)));
    }

    @Override
    public String getBackFaceClassName() {
        return "LocthwainScorn";
    }
}
