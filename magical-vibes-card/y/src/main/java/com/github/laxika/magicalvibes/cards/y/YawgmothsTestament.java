package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AllowPlayFaceUpCardsFromExileThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOnBottomOfLibraryInsteadOfGraveyardOrExileEffect;

@CardRegistration(set = "MB1", collectorNumber = "52")
public class YawgmothsTestament extends Card {

    public YawgmothsTestament() {
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new AllowPlayFaceUpCardsFromExileThisTurnEffect()));
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new PutCardsOnBottomOfLibraryInsteadOfGraveyardOrExileEffect()));
    }
}
