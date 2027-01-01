package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenBlockingCombatOpponentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokensAttackingEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "BNG", collectorNumber = "5")
@CardRegistration(set = "SLD", collectorNumber = "497")
public class BrimazKingOfOreskos extends Card {

    public BrimazKingOfOreskos() {
        CreateTokenEffect attackingCat =
                CreateTokenEffect.creature("Cat Soldier", 1, 1, CardColor.WHITE, CardSubtype.CAT, CardSubtype.SOLDIER)
                        .withKeywords(Keyword.VIGILANCE);
        CreateTokenEffect blockingCat =
                CreateTokenEffect.creature("Cat Soldier", 1, 1, CardColor.WHITE, CardSubtype.CAT, CardSubtype.SOLDIER)
                        .withKeywords(Keyword.VIGILANCE);
        addTrigger(Triggers.attacks(), new CreateTokensAttackingEffect(1, attackingCat));
        addTrigger(Triggers.blocks(), new CreateTokenBlockingCombatOpponentEffect(blockingCat));
    }
}
