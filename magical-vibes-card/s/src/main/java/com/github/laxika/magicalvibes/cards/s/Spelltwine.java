package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.CopyImprintedCardAndMayCastCopyEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import java.util.List;

@CardRegistration(set = "M13", collectorNumber = "68")
@CardRegistration(set = "DDM", collectorNumber = "34")
@CardRegistration(set = "C16", collectorNumber = "97")
@CardRegistration(set = "C17", collectorNumber = "94")
public class Spelltwine extends Card {

    public Spelltwine() {
        CardPredicate instantOrSorcery = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT), new CardTypePredicate(CardType.SORCERY)));

        // The exile stays unbound so it exiles the targets of both groups.
        target(new GraveyardCardPredicateTargetFilter(instantOrSorcery, GraveyardSearchScope.CONTROLLERS_GRAVEYARD));
        target(new GraveyardCardPredicateTargetFilter(instantOrSorcery, GraveyardSearchScope.OPPONENT_GRAVEYARD));
        addSpellEffect(ExileCardsEffect.cards(Subjects.allOf(
                Subjects.targetCardDeclaredElsewhere(0, instantOrSorcery, GraveyardSearchScope.CONTROLLERS_GRAVEYARD),
                Subjects.targetCardDeclaredElsewhere(1, instantOrSorcery, GraveyardSearchScope.OPPONENT_GRAVEYARD))));
        addSpellEffect(CopyImprintedCardAndMayCastCopyEffect.of(Subjects.cardsThisWay(StepKind.EXILE)).castingIfAble());

        // Exile Spelltwine.
        addSpellEffect(new ExileSpellEffect());
    }
}
