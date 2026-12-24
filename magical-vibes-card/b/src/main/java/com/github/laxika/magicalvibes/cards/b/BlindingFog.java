package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "XLN", collectorNumber = "177")
public class BlindingFog extends Card {

    public BlindingFog() {
        // Prevent all damage that would be dealt to creatures this turn.
        addSpellEffect(PreventDamageEffect.to(Subjects.allCreatures()));
        // Creatures you control gain hexproof until end of turn.
        addSpellEffect(new GrantKeywordEffect(Keyword.HEXPROOF, Subjects.otherCreaturesYouControl()));
    }
}
