package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "M20", collectorNumber = "6")
public class ApostleOfPurifyingLight extends Card {

    public ApostleOfPurifyingLight() {
        addStaticEffect(new ProtectionFromColorsEffect(Set.of(CardColor.BLACK)));
        // {2}: Exile target card from a graveyard.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(ExileCardsEffect.cards(Subjects.targetCard(null, GraveyardSearchScope.ALL_GRAVEYARDS))),
                "{2}: Exile target card from a graveyard."
        ));
    }
}
