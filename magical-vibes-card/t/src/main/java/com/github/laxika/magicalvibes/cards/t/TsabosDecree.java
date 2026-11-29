package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "INV", collectorNumber = "129")
public class TsabosDecree extends Card {

    public TsabosDecree() {
        addSpellEffect(new ChooseCreatureTypeAtResolutionEffect());
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        )).addSpellEffect(RevealCardsFromHandEffect.hand(Subjects.targetPlayer()));
        addSpellEffect(new DiscardCardsEffect(Subjects.cardsInHands(Subjects.targetPlayerDeclaredElsewhere(),
                new CardAllOfPredicate(List.of(new CardTypePredicate(CardType.CREATURE),
                        new CardHasTypeChosenThisResolutionPredicate())))));
        addSpellEffect(new DestroyTargetPermanentEffect(Subjects.controlledBy(
                Subjects.targetPlayerDeclaredElsewhere(), new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(), new PermanentHasTypeChosenThisResolutionPredicate()))),
                true));
    }
}
