package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.CreatureDeathsThisTurn;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;

@CardRegistration(set = "AFR", collectorNumber = "100")
@CardRegistration(set = "SLD", collectorNumber = "1014")
public class EbondeathDracolich extends Card {

    public EbondeathDracolich() {
        addStaticEffect(new EntersTappedEffect());
        addCastingOption(new GraveyardCast(
                AmountComparison.atLeast(new CreatureDeathsThisTurn(
                new CardNotPredicate(new CardNamedPredicate("Ebondeath, Dracolich")), CountScope.ANY_PLAYER), 1)));
    }
}
