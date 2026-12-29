package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PlayersInGame;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "LTC", collectorNumber = "260")
@CardRegistration(set = "C16", collectorNumber = "24")
public class SeedsOfRenewal extends Card {

    public SeedsOfRenewal() {
        // Undaunted: this spell costs {1} less to cast for each opponent.
        addStaticEffect(new ReduceOwnCastCostEffect(new Sum(new PlayersInGame(), new Fixed(-1))));

        // Return up to two target cards from your graveyard to your hand.
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2)));

        // Exile Seeds of Renewal.
        addSpellEffect(new ExileSpellEffect());
    }
}
