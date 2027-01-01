package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;


@CardRegistration(set = "ROE", collectorNumber = "39")
@CardRegistration(set = "C14", collectorNumber = "82")
public class NomadsAssembly extends Card {

    public NomadsAssembly() {
        addSpellEffect(
                CreateTokenEffect.creature("Kor Soldier", 1, 1, CardColor.WHITE, CardSubtype.KOR, CardSubtype.SOLDIER)
                        .withAmount(new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER)));
    }
}
