package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import java.util.List;

import static com.github.laxika.magicalvibes.model.effect.Subjects.cardsThisWay;
import static com.github.laxika.magicalvibes.model.effect.Subjects.targetPlayer;

@CardRegistration(set = "M19", collectorNumber = "228")
@CardRegistration(set = "AFC", collectorNumber = "201")
@CardRegistration(set = "OTC", collectorNumber = "254")
public class ChaosWand extends Card {

    public ChaosWand() {
        CardPredicate instantOrSorcery = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT), new CardTypePredicate(CardType.SORCERY)));
        addActivatedAbility(new ActivatedAbility(
                true,
                "{4}",
                List.of(
                        new ExileCardsFromTopUntilEffect(targetPlayer(), instantOrSorcery),
                        CastCardEffect.of(cardsThisWay(StepKind.EXILE, instantOrSorcery)).withoutPayingItsManaCost(),
                        PutCardsIntoLibraryEffect.onBottomInRandomOrder(cardsThisWay(StepKind.EXILE))),
                "{4}, {T}: Target opponent exiles cards from the top of their library until they exile an instant or sorcery card. You may cast that card without paying its mana cost. Then put the exiled cards that weren't cast this way on the bottom of that library in a random order.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                        "You must target an opponent.")));
    }
}
