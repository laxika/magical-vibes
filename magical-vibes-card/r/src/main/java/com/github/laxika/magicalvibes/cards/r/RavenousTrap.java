package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsPutIntoGraveyardThisTurn;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;

import java.util.List;

@CardRegistration(set = "ZEN", collectorNumber = "109")
@CardRegistration(set = "2XM", collectorNumber = "103")
public class RavenousTrap extends Card {

    public RavenousTrap() {
        addCastingOption(new AlternateHandCast(
                List.of(),
                Conditions.anOpponent(
                        AmountComparison.atLeast(new CardsPutIntoGraveyardThisTurn(null, CountScope.CONTROLLER), 3)),
                false));
        addSpellEffect(new ExileCardsEffect(GraveyardExileScope.TARGET_PLAYER_ENTIRE));
    }
}
