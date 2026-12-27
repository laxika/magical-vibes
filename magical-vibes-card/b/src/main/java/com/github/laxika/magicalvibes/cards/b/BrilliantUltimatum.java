package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SeparateIntoPilesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ALA", collectorNumber = "159")
public class BrilliantUltimatum extends Card {

    public BrilliantUltimatum() {
        addSpellEffect(ExileTopCardOfOwnLibraryEffect.of(Subjects.you(), 5));
        addSpellEffect(ChoosePlayerEffect.opponent());
        addSpellEffect(SeparateIntoPilesEffect.cards(Subjects.cardsThisWay(StepKind.EXILE), Subjects.you(), "cards")
                .separatedBy(Subjects.playersThisWay(StepKind.CHOOSE)));
        addSpellEffect(CastCardsWithoutPayingManaCostEffect.anyNumber(Subjects.cardsThisWay(StepKind.CHOOSE))
                .playingLandsToo());
    }
}
