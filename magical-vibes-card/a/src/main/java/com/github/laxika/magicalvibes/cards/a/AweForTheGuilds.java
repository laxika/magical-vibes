package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsMonocoloredPredicate;

@CardRegistration(set = "DGM", collectorNumber = "31")
public class AweForTheGuilds extends Card {

    public AweForTheGuilds() {
        // Monocolored creatures can't block this turn.
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new CantBlockEffect(
                Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsMonocoloredPredicate()))));
    }
}
