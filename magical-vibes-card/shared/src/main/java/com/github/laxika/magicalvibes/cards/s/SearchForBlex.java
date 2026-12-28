package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;

public class SearchForBlex extends Card {

    public SearchForBlex() {
        addSpellEffect(new LookAtTopCardsEffect(new Fixed(5), new Fixed(5), null, LookDestination.GRAVEYARD, false,
                LibrarySearchDestination.HAND, true));
        addSpellEffect(new LoseLifeEffect(new Scaled(new AmountThisWay(StepKind.CHOOSE), 3), Subjects.you()));
    }
}
