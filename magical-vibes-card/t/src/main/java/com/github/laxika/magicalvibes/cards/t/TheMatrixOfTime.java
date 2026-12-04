package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "WHO", collectorNumber = "589")
public class TheMatrixOfTime extends Card {

    public TheMatrixOfTime() {
        addTrigger(Triggers.planeswalkToThis(),
                ExileTopCardOfOwnLibraryEffect.linkedToSource(Subjects.eachPlayer()));
        addStaticEffect(new AllowCastFromCardsExiledWithSourceEffect(false, null, false, true, 0));

        // Both exiling abilities are linked to "cards exiled with The Matrix of Time" (CR 607.2a), so the card
        // the follow-up exiles may be played too.
        CardEffect playedCardFollowUp = SequenceEffect.of(
                new LoseLifeEffect(3, Subjects.ownerOf(Subjects.triggeringCard())),
                ExileTopCardOfOwnLibraryEffect.linkedToSource(Subjects.ownerOf(Subjects.triggeringCard())));
        addTrigger(Triggers.youCastSpell().exiledWithThis(), playedCardFollowUp);
        addTrigger(Triggers.youPlayLand().exiledWithThis(), playedCardFollowUp);
        addTrigger(Triggers.chaosEnsues(), CreateTokenEffect.ofTreasureToken(2));
    }
}
