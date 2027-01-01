package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;


@CardRegistration(set = "40K", collectorNumber = "63")
public class TheirNumberIsLegion extends Card {

    public TheirNumberIsLegion() {
        addCastingOption(new GraveyardCast());

        addSpellEffect(
                CreateTokenEffect.creature("Necron Warrior", 2, 2, CardColor.BLACK,
                        CardSubtype.NECRON, CardSubtype.WARRIOR)
                        .withAmount(new XValue()).withTypes(CardType.ARTIFACT).tapped());
        addSpellEffect(new GainLifeEffect(new PermanentCount(
                new PermanentIsArtifactPredicate(), CountScope.CONTROLLER)));
        addSpellEffect(new ExileSpellEffect());
    }
}
