package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.GraveyardCardThreshold;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ODY", collectorNumber = "184")
public class Demoralize extends Card {

    public Demoralize() {
        // All creatures gain menace until end of turn.
        addSpellEffect(new GrantKeywordEffect(Keyword.MENACE, Subjects.allCreatures()));

        // Threshold — If there are seven or more cards in your graveyard, creatures can't block this turn.
        addSpellEffect(new ConditionalEffect(new GraveyardCardThreshold(7, null),
                GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                        new CantBlockEffect(Subjects.controlledBy(Subjects.eachPlayer())))));
    }
}
