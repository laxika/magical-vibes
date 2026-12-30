package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ZNR", collectorNumber = "108")
public class InscriptionOfRuin extends Card {

    public InscriptionOfRuin() {
        addStaticEffect(new KickerEffect("{2}{B}{B}"));

        var opponent = new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent.");
        var creatureCard = new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE),
                new CardMaxManaValuePredicate(2)));
        var lowManaCreature = new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentMaxManaValuePredicate(3))),
                "Target must be a creature with mana value 3 or less.");

        addSpellEffect(ChooseOneEffect.anyNumberWhen(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Target opponent discards two cards",
                        new DiscardEffect(2, Subjects.targetPlayer()), opponent),
                new ChooseOneEffect.ChooseOneOption(
                        "Return target creature card with mana value 2 or less from your graveyard to the battlefield",
                        PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(creatureCard)),
                new ChooseOneEffect.ChooseOneOption(
                        "Destroy target creature with mana value 3 or less",
                        new DestroyTargetPermanentEffect(), lowManaCreature)
        ), new Kicked()));
    }
}
