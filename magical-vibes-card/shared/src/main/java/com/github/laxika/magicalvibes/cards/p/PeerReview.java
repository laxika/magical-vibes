package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;

import java.util.List;
import java.util.Set;

/** Peer Review, the prepare spell of Semester Foreseer (FRA 39), Fatehold Chronologist (FRA 133) and Prudent Fateseer (FRA 146). */
public class PeerReview extends Card {

    public PeerReview() {
        // Create a 2/2 colorless Wizard Soldier creature token named Cadet. Surveil 1.
        addSpellEffect(new CreateTokenEffect("Cadet", 2, 2, null,
                List.of(CardSubtype.WIZARD, CardSubtype.SOLDIER), Set.of(), Set.of()));
        addSpellEffect(new SurveilEffect(1));
    }
}
