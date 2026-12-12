package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExileAccessScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerHasCardsInZoneAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;

@CardRegistration(set = "MRD", collectorNumber = "49")
public class SharedFate extends Card {

    public SharedFate() {
        // The drawing player chooses among their opponents with a card to exile (CR 608.2d); with none, nothing is
        // exiled, the draw still replaced (CR 121.6a).
        addStaticEffect(DrawReplacementEffect.instead(PlayerRelation.ANY,
                new ChoosePlayerEffect(Subjects.matching(Subjects.opponentsOf(Subjects.triggeringPlayer()),
                        new PlayerHasCardsInZoneAtLeastPredicate(Zone.LIBRARY, 1)),
                        "an opponent's library to exile the top card of")
                        .chosenBy(Subjects.triggeringPlayer()),
                ExileTopCardOfOwnLibraryEffect.linkedToSource(Subjects.playersThisWay(StepKind.CHOOSE))
                        .exiledFaceDown()
                        .exiledBy(Subjects.triggeringPlayer())
                        .lookedAtByExiler()));
        addStaticEffect(new AllowCastFromCardsExiledWithSourceEffect(false, ExileAccessScope.EXILER));
    }
}
