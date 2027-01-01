package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;

@CardRegistration(set = "SOS", collectorNumber = "108")
public class ArtisticProcess extends Card {

    public ArtisticProcess() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Artistic Process deals 6 damage to target creature",
                        DealDamageEffect.toTargetCreature(6)
                ),
                new ChooseOneEffect.ChooseOneOption(
                        "Artistic Process deals 2 damage to each creature you don't control",
                        DealDamageEffect.toEachCreature(2,
                                new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate()))
                ),
                new ChooseOneEffect.ChooseOneOption(
                        "Create a 3/3 blue and red Elemental creature token with flying. It gains haste until end of turn",
                        CreateTokenEffect.creature("Elemental", 3, 3, List.of(CardColor.BLUE, CardColor.RED),
                                CardSubtype.ELEMENTAL)
                                .withKeywords(Keyword.FLYING).gainingUntilEndOfTurn(Keyword.HASTE)
                )
        )));
    }
}
