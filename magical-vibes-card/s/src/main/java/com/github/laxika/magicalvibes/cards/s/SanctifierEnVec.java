package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "MH2", collectorNumber = "27")
public class SanctifierEnVec extends Card {

    public SanctifierEnVec() {
        Set<CardColor> protectedColors = Set.of(CardColor.BLACK, CardColor.RED);
        CardAnyOfPredicate blackOrRed = new CardAnyOfPredicate(List.of(
                new CardColorPredicate(CardColor.BLACK),
                new CardColorPredicate(CardColor.RED)
        ));

        addStaticEffect(new ProtectionFromColorsEffect(protectedColors));
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new ExileGraveyardCardsEffect(0, GraveyardExileScope.ALL_PLAYERS, blackOrRed));
        addStaticEffect(GraveyardExileReplacementEffect.permanentsAndCards(GraveyardExileReplacementEffect.Graveyards.ANY,
                new PermanentColorInPredicate(protectedColors), blackOrRed).includingTokens());
    }
}
