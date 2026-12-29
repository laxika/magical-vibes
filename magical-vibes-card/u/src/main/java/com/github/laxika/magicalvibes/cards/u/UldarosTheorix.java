package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.condition.WasCast;
import com.github.laxika.magicalvibes.model.effect.CopyImprintedCardAndMayCastCopyEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "159")
public class UldarosTheorix extends Card {

    /** The nonland card types, one optional graveyard target for each. */
    private static final List<CardType> NONLAND_CARD_TYPES = List.of(
            CardType.ARTIFACT, CardType.BATTLE, CardType.CREATURE, CardType.ENCHANTMENT,
            CardType.INSTANT, CardType.KINDRED, CardType.PLANESWALKER, CardType.SORCERY);

    public UldarosTheorix() {
        CardPredicate nonland = new CardNotPredicate(new CardTypePredicate(CardType.LAND));

        // "Up to one target nonland card of each card type": one optional group per type. A card is chosen
        // at most once, so a multi-typed card fills one of its types' slots.
        ExileCardsEffect exile = ExileCardsEffect.cards(Subjects.anyNumberOfTargetGraveyardCards(nonland,
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD));
        for (CardType type : NONLAND_CARD_TYPES) {
            target(new GraveyardCardPredicateTargetFilter(
                    new CardAllOfPredicate(List.of(nonland, new CardTypePredicate(type))),
                    GraveyardSearchScope.CONTROLLERS_GRAVEYARD), 0, 1).bindEffect(exile);
        }

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(new WasCast(true)),
                exile,
                CopyImprintedCardAndMayCastCopyEffect.of(Subjects.cardsThisWay(StepKind.EXILE))
                        .castingAnyNumber()
                        .withTotalManaValueAtMost(6));
    }
}
