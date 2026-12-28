package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "OTC", collectorNumber = "150")
@CardRegistration(set = "C19", collectorNumber = "21")
public class ThievingAmalgam extends Card {

    public ThievingAmalgam() {
        addTrigger(Triggers.upkeep(ActivePlayer.OPPONENT),
                PutCardsOntoBattlefieldEffect.topCardOfTheirLibrary(Subjects.triggeringPlayer()).manifested());

        // "A creature you control but don't own" includes this card itself while an opponent owns it
        // (it can be controlled by another player's Control Magic effect).
        // "You gain 2 life" doesn't depend on the loss: you gain it even when no player loses life (ruling).
        addTrigger(Triggers.creatureDies(
                        new PermanentNotPredicate(new PermanentOwnedBySourceControllerPredicate()),
                        ObjectRelation.YOU_CONTROL),
                new LoseLifeEffect(2, Subjects.ownerOf(Subjects.triggering())),
                new GainLifeEffect(2));
    }
}
