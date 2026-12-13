package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastExiledCardWithNormalCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastInstantOrSorceryCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.MayPlayExiledCardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Queues one exclusive cast offer for an instant or sorcery exiled with the source. A paid offer reaches a card by
 * either face that is an instant or sorcery and casts only such a face, each face judged by its own characteristics
 * (CR 601.3e, 712.8c, 716.3a); the free cast doesn't carry the filter, so it is offered only by the card itself.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MayCastInstantOrSorceryCardsExiledWithSourceEffectHandler implements NormalEffectHandlerBean {

    private static final CardPredicate INSTANT_OR_SORCERY = new CardAnyOfPredicate(List.of(
            new CardTypePredicate(CardType.INSTANT), new CardTypePredicate(CardType.SORCERY)));

    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MayCastInstantOrSorceryCardsExiledWithSourceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID sourcePermanentId = entry.getSourcePermanentId();
        if (sourcePermanentId == null) {
            return;
        }

        MayCastInstantOrSorceryCardsExiledWithSourceEffect castEffect =
                (MayCastInstantOrSorceryCardsExiledWithSourceEffect) effect;
        List<Card> exiled = gameData.getCardsExiledWith(sourcePermanentId, entry.getCard()).stream()
                .filter(card -> isInstantOrSorcery(gameData, card) || (!castEffect.withoutPayingManaCost()
                        && isInstantOrSorcery(gameData, CastingPermissionService.otherFaceSpellCharacteristics(card))))
                .toList();
        if (exiled.isEmpty()) {
            return;
        }

        UUID offerGroupId = UUID.randomUUID();
        for (Card card : exiled) {
            CardEffect offer = castEffect.withoutPayingManaCost()
                    ? new MayPlayExiledCardWithoutPayingManaCostEffect(true)
                    : new MayCastExiledCardWithNormalCostEffect(
                            offerGroupId,
                            castEffect.putOnBottomOfOwnersLibraryInsteadOfGraveyard(),
                            castEffect.anyManaType(),
                            null,
                            INSTANT_OR_SORCERY);
            gameData.pendingMayAbilities.add(new PendingMayAbility(
                    card,
                    entry.getControllerId(),
                    List.of(offer),
                    GameText.builder()
                            .text("Cast ")
                            .ref(FaceDownVisibility.ref(gameData, card))
                            .text(castEffect.withoutPayingManaCost() ? " without paying its mana cost?" : "?")
                            .build(),
                    card.getId(),
                    null,
                    sourcePermanentId));
        }
        gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                castEffect.withoutPayingManaCost()
                        ? " offers a free instant or sorcery cast from among the cards exiled with it."
                        : " offers a normal-cost instant or sorcery cast from among the cards exiled with it."));
        log.info("Game {} - {} offers {} {} cast(s) from source-linked exile",
                gameData.id, entry.getCard().getName(), exiled.size(),
                castEffect.withoutPayingManaCost() ? "free" : "normal-cost");
    }

    private boolean isInstantOrSorcery(GameData gameData, Card face) {
        return face != null && predicateEvaluationService.matchesCardPredicate(face, INSTANT_OR_SORCERY, null, gameData);
    }
}
