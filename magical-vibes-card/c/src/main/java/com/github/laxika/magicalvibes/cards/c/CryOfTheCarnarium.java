package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.effect.ExileCreaturesInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "RNA", collectorNumber = "70")
public class CryOfTheCarnarium extends Card {

    public CryOfTheCarnarium() {
        addSpellEffect(BoostEffect.allCreatures(-2, -2));
        addSpellEffect(ExileCardsEffect.allPlayersMatchingFromBattlefieldThisTurn(
                new CardTypePredicate(CardType.CREATURE)));
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new ExileCreaturesInsteadOfDyingEffect()));
    }
}
