package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;

import java.util.List;

@CardRegistration(set = "SOC", collectorNumber = "12")
@CardRegistration(set = "SOC", collectorNumber = "62")
public class CeaselessConflict extends Card {

    public CeaselessConflict() {
        addSpellEffect(DestroyTargetPermanentEffect.all(new PermanentIsCreaturePredicate()));
        addSpellEffect(
                CreateTokenEffect.creature("Spirit", 3, 2, List.of(CardColor.RED, CardColor.WHITE), CardSubtype.SPIRIT)
                        .withAmount(new AmountThisWay(StepKind.DESTROY)
                .matching(new PermanentNotPredicate(new PermanentIsTokenPredicate()))
                .controlledByYou()));
    }
}
