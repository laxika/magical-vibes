package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.amount.CardsPutIntoGraveyardFromHandOrLibraryThisTurn;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "TDC", collectorNumber = "30")
@CardRegistration(set = "TDC", collectorNumber = "70")
public class WelcomeTheDead extends Card {

    public WelcomeTheDead() {
        addSpellEffect(SequenceEffect.of(
                new DrawCardEffect(2),
                new DiscardEffect(1, Subjects.you()),
                new LoseLifeEffect(2),
                tappedBlackZombie(new CardsPutIntoGraveyardFromHandOrLibraryThisTurn())
        ));
        addCastingOption(new FlashbackCast("{5}{B}"));
    }

    private static CreateTokenEffect tappedBlackZombie(
            CardsPutIntoGraveyardFromHandOrLibraryThisTurn amount) {
        return CreateTokenEffect.creature("Zombie Druid", 2, 2, CardColor.BLACK, CardSubtype.ZOMBIE, CardSubtype.DRUID)
                .withAmount(amount).tapped();
    }
}
