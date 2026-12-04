package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.SeekThreeLandsThenChooseEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Resolves Song of Seasons' three seeks, one card for each filter, as one {@link StepKind#SEEK} step, then puts the
 * card choices after it as steps over {@code cardsThisWay(SEEK)}: one sought card chosen and put onto the battlefield,
 * then one of those still in the hand chosen and put into the graveyard (not discarded).
 */
@Component
@RequiredArgsConstructor
public class SeekThreeLandsThenChooseEffectHandler implements NormalEffectHandlerBean {

    private static final List<CardPredicate> SEEK_FILTERS = List.of(
            landWithSubtype(CardSubtype.MOUNTAIN),
            landWithSubtype(CardSubtype.FOREST),
            new CardAllOfPredicate(List.of(
                    new CardTypePredicate(CardType.LAND),
                    new CardNotPredicate(new CardSubtypePredicate(CardSubtype.MOUNTAIN)),
                    new CardNotPredicate(new CardSubtypePredicate(CardSubtype.FOREST)))));

    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SeekThreeLandsThenChooseEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        List<Card> library = gameData.playerDecks.get(controllerId);
        entry.recordStep(StepKind.SEEK, StepOutcome.NONE);
        if (library == null || library.isEmpty()) {
            return;
        }

        List<Card> soughtCards = new ArrayList<>(SEEK_FILTERS.size());
        for (CardPredicate filter : SEEK_FILTERS) {
            List<Card> matchingCards = library.stream()
                    .filter(card -> !card.isToken())
                    .filter(card -> predicateEvaluationService.matchesCardPredicate(
                            card, filter, null, gameData, controllerId))
                    .toList();
            if (matchingCards.isEmpty()) {
                continue;
            }

            Card chosen = matchingCards.get(ThreadLocalRandom.current().nextInt(matchingCards.size()));
            library.removeIf(card -> card.getId().equals(chosen.getId()));
            soughtCards.add(chosen);
        }

        if (soughtCards.isEmpty()) {
            return;
        }

        List<MovedCard> movedCards = new ArrayList<>(soughtCards.size());
        for (Card soughtCard : soughtCards) {
            gameData.addCardToHand(controllerId, soughtCard);
            movedCards.add(gameData.boundToStay(
                    new MovedCard(soughtCard.getId(), soughtCard.getId(), Zone.HAND, controllerId)));
        }
        ActionEvents.sought(gameData, controllerId, soughtCards);
        entry.recordStep(StepKind.SEEK, StepOutcome.ofObjects(
                soughtCards.stream().map(Card::getId).toList(), List.of(controllerId), movedCards));

        CardSubject sought = Subjects.cardsThisWay(StepKind.SEEK);
        CardSubject chosen = Subjects.cardsThisWay(StepKind.CHOOSE);
        entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(
                ChooseCardEffect.oneOf(sought, "one of those cards to put onto the battlefield"),
                new PutCardsOntoBattlefieldEffect(chosen),
                ChooseCardEffect.oneOf(sought, "one of the other cards to put into your graveyard"),
                new PutExiledCardsIntoOwnersGraveyardEffect(chosen)));
    }

    private static CardPredicate landWithSubtype(CardSubtype subtype) {
        return new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.LAND),
                new CardSubtypePredicate(subtype)));
    }
}
