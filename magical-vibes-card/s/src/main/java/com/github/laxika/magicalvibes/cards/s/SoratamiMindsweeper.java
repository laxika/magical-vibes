package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

import java.util.List;

@CardRegistration(set = "BOK", collectorNumber = "52")
public class SoratamiMindsweeper extends Card {

    public SoratamiMindsweeper() {
        // {2}, Return a land you control to its owner's hand: Target player mills two cards.
        addActivatedAbility(new ActivatedAbility(false, "{2}",
                List.of(ReturnPermanentToHandCost.youControl(new PermanentIsLandPredicate(), "land you control"),
                        new MillEffect(2, Subjects.targetPlayer())),
                "{2}, Return a land you control to its owner's hand: Target player mills two cards."));
    }
}
