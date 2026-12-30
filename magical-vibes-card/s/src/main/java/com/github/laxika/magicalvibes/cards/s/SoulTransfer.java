package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "NEO", collectorNumber = "122")
public class SoulTransfer extends Card {

    public SoulTransfer() {
        PermanentPredicate creatureOrPlaneswalker = new PermanentAnyOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentIsPlaneswalkerPredicate()));
        CardAnyOfPredicate creatureOrPlaneswalkerCard = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE),
                new CardTypePredicate(CardType.PLANESWALKER)));
        Condition controlsArtifactAndEnchantment = new AllOf(List.of(
                new ControlsPermanent(new PermanentIsArtifactPredicate()),
                new ControlsPermanent(new PermanentIsEnchantmentPredicate())));

        addSpellEffect(ChooseOneEffect.oneOrMoreWhen(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Exile target creature or planeswalker",
                        new ExileTargetPermanentEffect(creatureOrPlaneswalker),
                        new PermanentPredicateTargetFilter(
                                creatureOrPlaneswalker,
                                "Target must be a creature or planeswalker")),
                new ChooseOneEffect.ChooseOneOption(
                        "Return target creature or planeswalker card from your graveyard to your hand",
                        PutCardsIntoHandEffect.targetFromYourGraveyard(creatureOrPlaneswalkerCard))
        ), controlsArtifactAndEnchantment));
    }
}
