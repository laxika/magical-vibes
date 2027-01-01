package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.FlipCoinWinEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "6ED", collectorNumber = "275")
@CardRegistration(set = "5ED", collectorNumber = "354")
@CardRegistration(set = "4ED", collectorNumber = "301")
@CardRegistration(set = "SUM", collectorNumber = "237")
@CardRegistration(set = "3ED", collectorNumber = "237")
@CardRegistration(set = "ME4", collectorNumber = "184")
@CardRegistration(set = "ARN", collectorNumber = "58")
public class BottleOfSuleiman extends Card {

    public BottleOfSuleiman() {
        // {1}, Sacrifice this artifact: Flip a coin. If you win, create a 5/5 colorless
        // Djinn artifact creature token with flying. If you lose, this deals 5 damage to you.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(
                        new SacrificeSelfCost(),
                        new FlipCoinWinEffect(
                                CreateTokenEffect.colorlessCreature("Djinn", 5, 5, CardSubtype.DJINN)
                                        .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING),
                                DealDamageEffect.to(Subjects.you(), 5))
                ),
                "{1}, Sacrifice Bottle of Suleiman: Flip a coin. If you win the flip, create a 5/5 colorless "
                        + "Djinn artifact creature token with flying. If you lose the flip, Bottle of Suleiman deals 5 damage to you."
        ));
    }
}
