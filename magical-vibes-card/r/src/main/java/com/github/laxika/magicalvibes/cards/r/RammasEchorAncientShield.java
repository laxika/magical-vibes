package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "LTC", collectorNumber = "505")
@CardRegistration(set = "LTC", collectorNumber = "549")
public class RammasEchorAncientShield extends Card {

    private static final CreateTokenEffect WALL_TOKEN =
            CreateTokenEffect.creature("Wall", 0, 3, CardColor.WHITE, CardSubtype.WALL).withKeywords(Keyword.DEFENDER);

    public RammasEchorAncientShield() {
        // Whenever you cast your second spell each turn, draw a card, then create a 0/3 white
        // Wall creature token with defender.
        addTrigger(Triggers.youCastSpell().nthThisTurn(2), new DrawCardEffect(), WALL_TOKEN);

        // At the beginning of combat on your turn, creatures you control with defender gain
        // exalted until end of turn.
        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                new GrantKeywordEffect(Keyword.EXALTED, Subjects.creaturesYouControl(),
                        new PermanentHasKeywordPredicate(Keyword.DEFENDER)));
    }
}
