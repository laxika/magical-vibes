package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;


/** Peer Review, the prepare spell of Semester Foreseer (FRA 39), Fatehold Chronologist (FRA 133) and Prudent Fateseer (FRA 146). */
public class PeerReview extends Card {

    public PeerReview() {
        // Create a 2/2 colorless Wizard Soldier creature token named Cadet. Surveil 1.
        addSpellEffect(CreateTokenEffect.colorlessCreature("Cadet", 2, 2, CardSubtype.WIZARD, CardSubtype.SOLDIER));
        addSpellEffect(new SurveilEffect(1));
    }
}
