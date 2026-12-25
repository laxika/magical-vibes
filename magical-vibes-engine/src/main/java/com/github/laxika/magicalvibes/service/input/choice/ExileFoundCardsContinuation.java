package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Cards chosen from a player's hand, graveyard and library are exiled together. */
@Component
@RequiredArgsConstructor
public class ExileFoundCardsContinuation implements CardChoiceContinuation<CardChoiceContext.ExileFoundCards> {

    private final PermanentRemovalService permanentRemovalService;
    private final GameLogService gameLogService;

    @Override
    public Set<Class<? extends CardChoiceContext.ExileFoundCards>> contextTypes() {
        return Set.of(CardChoiceContext.ExileFoundCards.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext.ExileFoundCards context,
                          List<Card> cards) {
        UUID ownerId = context.ownerId();
        Set<UUID> chosenIds = cards.stream().map(Card::getId).collect(Collectors.toCollection(HashSet::new));
        chosenIds.addAll(context.alwaysFoundIds());
        List<Card> hand = gameData.playerHands.getOrDefault(ownerId, List.of());
        List<Card> library = gameData.playerDecks.getOrDefault(ownerId, List.of());
        List<Card> fromHand = chosen(hand, chosenIds);
        List<Card> fromGraveyard = chosen(gameData.playerGraveyards.getOrDefault(ownerId, List.of()), chosenIds);
        List<Card> fromLibrary = chosen(library, chosenIds);
        List<Card> exiled = Stream.of(fromHand, fromGraveyard, fromLibrary).flatMap(List::stream).toList();
        // The cards leave their zones and are exiled as one event (CR 603.2c).
        gameData.runAsSingleCardExileBatch(() -> {
            if (!fromHand.isEmpty()) {
                hand.removeAll(fromHand);
            }
            permanentRemovalService.removeCardsFromGraveyardForExile(gameData, ownerId, fromGraveyard);
            if (!fromLibrary.isEmpty()) {
                library.removeAll(fromLibrary);
            }
            for (Card card : exiled) {
                if (context.sourcePermanentId() == null) {
                    gameData.addToExile(ownerId, card);
                } else {
                    gameData.addToExile(ownerId, card, context.sourcePermanentId());
                }
            }
        });

        StackEntry resolving = gameData.pendingEffectResolutionEntry;
        boolean shuffles = context.shufflesLibrary() && !shuffledLater(gameData, resolving);
        if (shuffles && gameData.playerDecks.get(ownerId) != null) {
            LibraryShuffleHelper.shuffleLibrary(gameData, ownerId);
        }
        if (resolving != null && !exiled.isEmpty()) {
            resolving.addToStep(StepKind.EXILE, StepOutcome
                    .ofObjects(exiled.stream().map(Card::getId).toList(), List.of(ownerId))
                    .withFromHand(fromHand.size()));
        }
        log(gameData, player, context, exiled, shuffles);
        if (resolving != null && context.followUp() != null) {
            resolving.setEventValue(fromHand.size());
            resolving.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, List.of(context.followUp()));
        }
        return Epilogue.FINISH;
    }

    private static List<Card> chosen(List<Card> zone, Set<UUID> chosenIds) {
        return zone.stream().filter(card -> chosenIds.contains(card.getId())).toList();
    }

    /** Whether the resolving spell shuffles that library itself afterwards, so that player shuffles only once. */
    private static boolean shuffledLater(GameData gameData, StackEntry resolving) {
        if (resolving == null) {
            return false;
        }
        List<CardEffect> effects = resolving.getEffectsToResolve();
        return effects.subList(Math.min(gameData.pendingEffectResolutionIndex, effects.size()), effects.size())
                .stream().anyMatch(effect -> effect instanceof ShuffleLibraryEffect shuffle && shuffle.targetPlayer());
    }

    private void log(GameData gameData, Player player, CardChoiceContext.ExileFoundCards context, List<Card> exiled,
                     boolean shuffles) {
        String owner = gameData.playerIdToName.get(context.ownerId());
        GameLog.Builder line = GameLog.builder().text(player.getUsername() + " exiles ");
        if (context.cardNames() != null) {
            line.text(exiled.size() + " card" + (exiled.size() == 1 ? "" : "s") + " named \"" + context.cardNames()
                    + "\"");
        } else if (exiled.isEmpty()) {
            line.text("no card");
        } else {
            for (int i = 0; i < exiled.size(); i++) {
                line.text(i == 0 ? "" : ", ").card(exiled.get(i));
            }
        }
        gameLogService.append(gameData, line.text(" from " + owner + "'s " + searchedZones(context) + "."
                + (shuffles ? " " + owner + " shuffles their library." : "")).build());
    }

    /** The zones the cards could come from. */
    private static String searchedZones(CardChoiceContext.ExileFoundCards context) {
        Set<Zone> zones = context.searchedZones().zones();
        if (zones.isEmpty()) {
            // No search to show: only a choice that shuffles the library could have found a card there.
            return context.shufflesLibrary() ? "hand, graveyard, and library" : "hand and graveyard";
        }
        List<String> names = Stream.of(Zone.HAND, Zone.GRAVEYARD, Zone.LIBRARY)
                .filter(zones::contains)
                .map(zone -> zone.name().toLowerCase(Locale.ROOT))
                .toList();
        return switch (names.size()) {
            case 1 -> names.getFirst();
            case 2 -> names.getFirst() + " and " + names.getLast();
            default -> names.get(0) + ", " + names.get(1) + ", and " + names.get(2);
        };
    }
}
