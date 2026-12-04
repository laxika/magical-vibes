package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.TransmuteArtifactSearchEffect;
import com.github.laxika.magicalvibes.model.effect.TransmuteArtifactSelectedCardEffect;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TransmuteArtifactSearchEffectHandler implements NormalEffectHandlerBean {

    private final PredicateEvaluationService predicateEvaluationService;
    private final LibrarySearchSupport librarySearchSupport;
    private final AmountEvaluationService amountEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return TransmuteArtifactSearchEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        if (controllerId == null) {
            return;
        }
        // "The sacrificed artifact's mana value": the spell's sacrifice step, as the artifact last existed (CR 608.2h).
        int sacrificedManaValue = amountEvaluationService.evaluate(gameData, AmountThisWay.sacrificedManaValue(),
                AmountContext.forStackEntry(entry, null));
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, true);
        if (begun == null) {
            return;
        }

        List<Card> deck = gameData.playerDecks.get(controllerId);
        if (deck == null || deck.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true, gameData.playerIdToName.get(controllerId)
                    + " searches their library but it is empty. Library is shuffled.");
            return;
        }

        CardTypePredicate artifactCard = new CardTypePredicate(CardType.ARTIFACT);
        List<Card> matchingCards = begun.searchableCards(gameData).stream()
                .filter(card -> predicateEvaluationService.matchesCardPredicate(
                        card, artifactCard, null, gameData, controllerId))
                .toList();
        if (matchingCards.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true, gameData.playerIdToName.get(controllerId)
                    + " searches their library but finds no artifact cards. Library is shuffled.");
            return;
        }

        String prompt = "Search your library for an artifact card.";
        LibrarySearchParams params = LibrarySearchParams.builder(controllerId, new ArrayList<>(matchingCards))
                .reveals(true)
                .canFailToFind(true)
                .destination(LibrarySearchDestination.REVEAL_ONLY)
                .filterPredicate(artifactCard)
                .shuffleAfterSelection(true)
                .followUp(LibrarySearchFollowUp.forSelectedCard(
                        new CardTruePredicate(), new TransmuteArtifactSelectedCardEffect(sacrificedManaValue)))
                .build();
        librarySearchSupport.sendLibrarySearchToPlayer(gameData, begun, params, prompt, true);
    }
}
