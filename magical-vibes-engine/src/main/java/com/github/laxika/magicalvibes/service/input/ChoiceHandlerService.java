package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.input.choice.ChoiceContinuationRegistry;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Takes a player's answer to a list choice ({@link PendingInteraction.ColorChoice}), which its context's choice
 * continuation carries out through {@link ChoiceContinuationRegistry}, and the cards chosen in a multi-zone exile
 * choice.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChoiceHandlerService {

    @Autowired @Lazy
    private PermanentRemovalService permanentRemovalService;
    private final GameLogService gameLogService;
    private final InputCompletionService inputCompletionService;
    private final ChoiceContinuationRegistry choiceContinuationRegistry;

    /**
     * Whether {@code context} asks the player to choose (name) a card name, so a static "the name
     * ... can't be chosen" ability (Glimpse, the Unthinkable) restricts the answer and its offered
     * suggestions. Liar's Pendulum's later yes/no guess shares the context but is not a name choice.
     */
    public static boolean isCardNameChoice(ChoiceContext context) {
        return context != null && context.acceptsUnlistedKey();
    }

    /**
     * Completes {@code key} as {@code player}'s answer to the awaited list choice: the registry checks it, clears the
     * prompt and runs the continuation of the choice's context.
     *
     * @throws IllegalStateException when no list choice is awaited, or the answer is refused
     */
    public void handleListChoice(GameData gameData, Player player, String key) {
        PendingInteraction.ColorChoice colorChoice =
                gameData.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        if (colorChoice == null) {
            throw new IllegalStateException("Not awaiting color choice");
        }
        choiceContinuationRegistry.completeList(gameData, player, colorChoice, key);
    }

    /**
     * The gain through which the resolving ability that asked for {@code permanent}'s choice came to it
     * ({@code StackEntry.getGainLink()}), so the choice is kept for the abilities gained with it (CR 607.5); {@code null}
     * for its own abilities and for a choice no ability of it is resolving to make ("as this enters").
     */
    public static String resolvingGainLink(GameData gameData, Permanent permanent) {
        StackEntry resolving = gameData.pendingEffectResolutionEntry;
        return resolving != null && permanent.getId().equals(resolving.getSourcePermanentId())
                ? resolving.getGainLink() : null;
    }

    public void handleMultiZoneExileCardsChosen(GameData gameData, Player player, List<UUID> cardIds) {
        if (gameData.interaction.activeInteraction(PendingInteraction.MultiZoneExileChoice.class) == null) {
            throw new IllegalStateException("Not awaiting multi-zone exile choice");
        }
        PendingInteraction.MultiZoneExileChoice ctx =
                gameData.interaction.activeInteraction(PendingInteraction.MultiZoneExileChoice.class);
        if (ctx == null || !player.getId().equals(ctx.playerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }

        // Validate selected card IDs against valid set
        List<UUID> validIds = ctx.validCardIds();
        if (cardIds.size() > ctx.maxCount()) {
            throw new IllegalStateException("Choose at most " + ctx.maxCount() + " cards");
        }
        if (cardIds.stream().distinct().count() != cardIds.size()) {
            throw new IllegalStateException("A card cannot be chosen more than once");
        }
        for (UUID id : cardIds) {
            if (!validIds.contains(id)) {
                throw new IllegalStateException("Invalid card ID: " + id);
            }
        }
        if (cardIds.size() > ctx.maxCount()) {
            throw new IllegalStateException("Too many cards selected");
        }
        if (new java.util.HashSet<>(cardIds).size() != cardIds.size()) {
            throw new IllegalStateException("A card cannot be selected more than once");
        }

        gameData.interaction.clearAwaitingInput();

        UUID targetPlayerId = ctx.targetPlayerId();
        UUID controllerId = ctx.controllerId();
        String cardName = ctx.cardName();
        String controllerName = gameData.playerIdToName.get(controllerId);
        String targetName = gameData.playerIdToName.get(targetPlayerId);

        Set<UUID> selectedIds = new java.util.HashSet<>(cardIds);
        if (ctx.exileAllMatchingGraveyardCards()) {
            gameData.playerGraveyards.getOrDefault(targetPlayerId, List.of()).stream()
                    .filter(card -> validIds.contains(card.getId()))
                    .map(Card::getId).forEach(selectedIds::add);
        }
        int exiledCount = 0;
        int handExiledCount = 0;
        List<UUID> exiledIds = new java.util.ArrayList<>();

        // Remove selected cards from hand
        List<Card> hand = gameData.playerHands.get(targetPlayerId);
        if (hand != null) {
            List<Card> toExile = hand.stream().filter(c -> selectedIds.contains(c.getId())).toList();
            hand.removeAll(toExile);
            for (Card card : toExile) {
                addSelectedMultiZoneExileCard(gameData, ctx, targetPlayerId, card);
            }
            exiledCount += toExile.size();
            toExile.forEach(card -> exiledIds.add(card.getId()));
            handExiledCount = toExile.size();
        }

        // Remove selected cards from graveyard
        List<Card> graveyard = gameData.playerGraveyards.get(targetPlayerId);
        if (graveyard != null) {
            List<Card> toExile = graveyard.stream().filter(c -> selectedIds.contains(c.getId())).toList();
            permanentRemovalService.removeCardsFromGraveyardForExile(gameData, targetPlayerId, toExile);
            for (Card card : toExile) {
                addSelectedMultiZoneExileCard(gameData, ctx, targetPlayerId, card);
            }
            exiledCount += toExile.size();
            toExile.forEach(card -> exiledIds.add(card.getId()));
        }

        // Remove selected cards from library
        List<Card> library = gameData.playerDecks.get(targetPlayerId);
        if (library != null) {
            List<Card> toExile = library.stream().filter(c -> selectedIds.contains(c.getId())).toList();
            library.removeAll(toExile);
            for (Card card : toExile) {
                addSelectedMultiZoneExileCard(gameData, ctx, targetPlayerId, card);
            }
            exiledCount += toExile.size();
            toExile.forEach(card -> exiledIds.add(card.getId()));
        }

        // Shuffle the target player's library, unless the resolving spell shuffles it itself afterwards
        // (Reap Intellect), so that player shuffles only once.
        boolean shuffledLaterByEffect = isTargetPlayerShuffleStillPending(gameData);
        boolean shuffles = ctx.shufflesLibrary() && !shuffledLaterByEffect;
        if (library != null && shuffles) {
            LibraryShuffleHelper.shuffleLibrary(gameData, targetPlayerId);
        }
        if (ctx.recordsExileStep() && exiledCount > 0 && gameData.pendingEffectResolutionEntry != null) {
            gameData.pendingEffectResolutionEntry.addToStep(StepKind.EXILE, StepOutcome
                    .ofObjects(exiledIds, List.of(targetPlayerId))
                    .withFromHand(handExiledCount));
        }

        String exileLog = controllerName + " exiles " + exiledCount + " card" + (exiledCount != 1 ? "s" : "")
                + " named \"" + cardName + "\" from " + targetName + "'s " + multiZoneExileSourceText(ctx) + "."
                + (shuffles ? " " + targetName + " shuffles their library." : "");
        gameLogService.append(gameData, GameLog.text(exileLog));
        log.info("Game {} - {} exiled {} card(s) named \"{}\" from {}'s zones",
                gameData.id, controllerName, exiledCount, cardName, targetName);

        if (ctx.followUpEffect() != null && gameData.pendingEffectResolutionEntry != null) {
            gameData.pendingEffectResolutionEntry.setEventValue(handExiledCount);
            gameData.pendingEffectResolutionEntry.insertEffectsToResolve(
                    gameData.pendingEffectResolutionIndex, List.of(ctx.followUpEffect()));
        }

        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    private boolean isTargetPlayerShuffleStillPending(GameData gameData) {
        StackEntry pending = gameData.pendingEffectResolutionEntry;
        if (pending == null) {
            return false;
        }
        List<CardEffect> effects = pending.getEffectsToResolve();
        return effects.subList(Math.min(gameData.pendingEffectResolutionIndex, effects.size()), effects.size())
                .stream().anyMatch(effect -> effect instanceof ShuffleLibraryEffect shuffle && shuffle.targetPlayer());
    }

    /** The zones the cards of a multi-zone exile choice could come from, as its log names them. */
    private static String multiZoneExileSourceText(PendingInteraction.MultiZoneExileChoice ctx) {
        Set<Zone> zones = ctx.searchedZones().zones();
        if (zones.isEmpty()) {
            // No search to show: only a choice that shuffles the library could have found a card there.
            return ctx.shufflesLibrary() ? "hand, graveyard, and library" : "hand and graveyard";
        }
        List<String> names = java.util.stream.Stream.of(Zone.HAND, Zone.GRAVEYARD, Zone.LIBRARY)
                .filter(zones::contains)
                .map(zone -> zone.name().toLowerCase(java.util.Locale.ROOT))
                .toList();
        return switch (names.size()) {
            case 1 -> names.getFirst();
            case 2 -> names.getFirst() + " and " + names.getLast();
            default -> names.get(0) + ", " + names.get(1) + ", and " + names.get(2);
        };
    }

    private void addSelectedMultiZoneExileCard(GameData gameData,
                                                PendingInteraction.MultiZoneExileChoice ctx,
                                                UUID ownerId, Card card) {
        if (ctx.sourcePermanentId() == null) {
            gameData.addToExile(ownerId, card);
        } else {
            gameData.addToExile(ownerId, card, ctx.sourcePermanentId());
        }
    }
}
