package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.p.PeerReview;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;

/** Fatehold Chronologist // Peer Review (FRA 133). */
@CardRegistration(set = "FRA", collectorNumber = "133")
public class FateholdChronologistPeerReview extends Card {

    public FateholdChronologistPeerReview() {
        setBackFaceCard(new PeerReview());
        // This creature enters prepared.
        addStaticEffect(new BecomePreparedEffect());
    }

    @Override
    public String getBackFaceClassName() {
        return "PeerReview";
    }
}
