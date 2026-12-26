package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DiscardFollowUp;
import com.github.laxika.magicalvibes.model.EumidianWastewakerState;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PlayersAsked;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EumidianWastewakerEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AsksDeathReplacementsFirst;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves Eumidian Wastewaker's "you and defending player each discard a card or sacrifice a permanent. You draw a
 * card for each land card put into a graveyard this way."
 *
 * <p>You, then the defending player, each choose to discard or to sacrifice (a player who can do only one of them
 * does that) and choose the card or permanent; nothing happens until both have chosen, and then the discards and the
 * sacrifice happen together (the card's ruling, CR 101.4). Who is still to choose and what was chosen is the entry's
 * {@link PlayersAsked}. Once all have chosen, the chosen permanents' CR 616.1 death replacement questions are asked
 * before anything happens (marked {@link AsksDeathReplacementsFirst}: until then it changes nothing but the recorded
 * choices, so the rerun resumes at the same point); then the discards are made, with every chosen permanent still on the
 * battlefield, so a replacement of a permanent being sacrificed still applies to them, and the chosen permanents leave
 * as one departure with those answers. A discard that waits for its owner's answer whether it goes on their library
 * ends that first attempt, so the death replacements are then asked by the departure. Only land cards that end up in a graveyard are counted: a land token,
 * a card that is a land only on the battlefield (Ashaya, Soul of the Wild) and a card a replacement put elsewhere are
 * not (the card's ruling).
 */
@Component
@RequiredArgsConstructor
public class EumidianWastewakerEffectHandler implements NormalEffectHandlerBean, AsksDeathReplacementsFirst {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PlayerInputService playerInputService;
    private final PlayerInteractionSupport playerInteractionSupport;
    private final DestructionSupport destructionSupport;
    private final GameQueryService gameQueryService;
    private final StepDepartureSupport stepDepartureSupport;
    private final GraveyardService graveyardService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EumidianWastewakerEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        EumidianWastewakerState state = gameData.eumidianWastewaker;
        if (state.sacrificing) {
            finish(gameData, entry, state);
            return;
        }
        PlayersAsked asked = entry.playersAsked(entry.getResolvingEffectIndex());
        if (asked == null) {
            state.reset();
            state.active = true;
            List<UUID> players = new ArrayList<>(List.of(entry.getControllerId()));
            UUID defendingPlayerId = defendingPlayerId(gameData, entry);
            if (defendingPlayerId != null && !defendingPlayerId.equals(entry.getControllerId())) {
                players.add(defendingPlayerId);
            }
            asked = PlayersAsked.asking(entry.getResolvingEffectIndex(), players);
        }
        asked = askNext(gameData, entry, state, asked.among(gameData.playerIds));
        if (asked.current() == null) {
            actTogether(gameData, entry, effect, state, asked);
        }
    }

    /**
     * Asks the next player who can do anything to discard or sacrifice, and which card or permanent; a player who can do
     * only one of them does that, and a lone permanent is chosen unasked. Returns where that leaves the choices, which
     * is what the entry keeps: nobody is left to ask once every player has chosen.
     */
    private PlayersAsked askNext(GameData gameData, StackEntry entry, EumidianWastewakerState state,
                                 PlayersAsked asked) {
        String sourceName = entry.getCard().getName();
        boolean asking = false;
        while (asked.current() != null && !asking) {
            UUID playerId = asked.current();
            List<UUID> permanentIds = sacrificeablePermanentIds(gameData, playerId, entry.getControllerId());
            List<Integer> handIndices = discardableIndices(gameData, playerId, entry.getControllerId());
            String mode = state.chosenMode != null ? state.chosenMode
                    : handIndices.isEmpty() ? ChoiceContext.EachPlayerSacrificeOrDiscardChoice.SACRIFICE
                    : permanentIds.isEmpty() ? ChoiceContext.EachPlayerSacrificeOrDiscardChoice.DISCARD
                    : null;
            state.chosenMode = null;
            if (mode == null) {
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        playerId, null, null,
                        new ChoiceContext.EachPlayerSacrificeOrDiscardChoice(playerId, sourceName),
                        List.of(
                                ChoiceContext.EachPlayerSacrificeOrDiscardChoice.SACRIFICE,
                                ChoiceContext.EachPlayerSacrificeOrDiscardChoice.DISCARD
                        ),
                        sourceName + " — sacrifice a permanent or discard a card."
                ));
                asking = true;
            } else if (ChoiceContext.EachPlayerSacrificeOrDiscardChoice.DISCARD.equals(mode)
                    && !handIndices.isEmpty()) {
                playerInputService.beginDiscardChoice(gameData, playerId, handIndices, "Choose a card to discard.", 1,
                        DiscardFollowUp.naming(List.of()));
                asking = true;
            } else if (permanentIds.size() > 1) {
                playerInputService.beginPermanentChoice(gameData, playerId, permanentIds,
                        new PermanentChoiceContext.EumidianWastewakerSacrifice(playerId),
                        sourceName + " — choose a permanent to sacrifice.");
                asking = true;
            } else {
                asked = permanentIds.isEmpty() ? asked.skipped()
                        : asked.answered(new PlayersAsked.Permanents(playerId, permanentIds));
            }
        }
        entry.setProgress(asked);
        return asked;
    }

    /**
     * Every player has chosen: the chosen cards are discarded, then the chosen permanents are sacrificed as one
     * departure.
     */
    private void actTogether(GameData gameData, StackEntry entry, CardEffect effect, EumidianWastewakerState state,
                             PlayersAsked asked) {
        List<UUID> chosenPermanentIds = asked.answers(PlayersAsked.Permanents.class).stream()
                .flatMap(chosen -> chosen.permanentIds().stream())
                .toList();
        if (!state.discarding) {
            List<PlayersAsked.Cards> discards = asked.answers(PlayersAsked.Cards.class);
            if (discards.stream().allMatch(discard -> graveyardService
                    .findDiscardToLibraryReplacementSource(gameData, discard.playerId()) == null)) {
                // CR 616.1: the sacrifices' death replacements are chosen before anything is discarded or sacrificed.
                destructionSupport.askDeathReplacementsBeforeSacrifice(gameData, chosenPermanentIds.stream()
                        .map(permanentId -> gameQueryService.findPermanentById(gameData, permanentId))
                        .filter(java.util.Objects::nonNull)
                        .toList());
            }
            gameData.deathReplacementsCanRerunEffect = false;
            gameData.rerunCurrentEffectAfterInteraction = false;
            state.discarding = true;
            discards.forEach(discard -> state.cardIds.addAll(discard.cardIds()));
            playerInteractionSupport.discardChosenCards(gameData, asked, entry.getControllerId());
            if (!gameData.pendingDiscards.isEmpty()) {
                // Resolved again, to sacrifice, once their owners answered whether they go on top of the library.
                return;
            }
        }
        gameData.deathReplacementsCanRerunEffect = false;
        gameData.rerunCurrentEffectAfterInteraction = false;
        gameData.discardCausedByOpponent = false;
        entry.setProgress(null);

        List<UUID> sacrifices = new ArrayList<>();
        for (UUID permanentId : chosenPermanentIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            if (permanent != null) {
                sacrifices.add(permanentId);
                state.cardIds.add(permanent.getCard().getId());
            }
        }
        if (sacrifices.isEmpty()) {
            finish(gameData, entry, state);
            return;
        }
        state.sacrificing = true;
        // A step departure: a CR 616.1 question ends the step before anything leaves, and the effect is resolved
        // again to count and draw once the sacrifice is done.
        if (stepDepartureSupport.departOrResolveAgain(gameData, entry, effect,
                DepartureBatch.of(StepDepartureSupport.sacrifices(sacrifices)))) {
            finish(gameData, entry, state);
        }
    }

    private void finish(GameData gameData, StackEntry entry, EumidianWastewakerState state) {
        int drawAmount = (int) state.cardIds.stream()
                .filter(cardId -> isLandCardInGraveyard(gameData, cardId))
                .count();
        entry.setEventValue(drawAmount);
        state.reset();
        gameData.rerunCurrentEffectAfterInteraction = false;
        if (drawAmount > 0) {
            playerInteractionSupport.applyDrawCards(gameData, entry.getControllerId(), drawAmount);
        }
    }

    /** Whether the card is now a land card in a graveyard; a token is no card (the card's ruling). */
    private boolean isLandCardInGraveyard(GameData gameData, UUID cardId) {
        Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
        return card != null && !card.isToken() && card.hasType(CardType.LAND);
    }

    private List<UUID> sacrificeablePermanentIds(GameData gameData, UUID playerId, UUID sourceControllerId) {
        return gameQueryService.canEffectCauseSacrifice(gameData, playerId, sourceControllerId)
                ? destructionSupport.collectPermanentIds(gameData, playerId,
                permanent -> !gameQueryService.cantBeChosenToSacrifice(gameData, permanent))
                : List.of();
    }

    /** Positions in the player's hand of the cards they can be made to discard. */
    private List<Integer> discardableIndices(GameData gameData, UUID playerId, UUID sourceControllerId) {
        return !playerId.equals(sourceControllerId) && gameQueryService.isDiscardPrevented(gameData, playerId)
                ? List.of()
                : IntStream.range(0, gameData.playerHands.getOrDefault(playerId, List.of()).size()).boxed().toList();
    }

    private UUID defendingPlayerId(GameData gameData, StackEntry entry) {
        UUID defendingPlayerId = gameQueryService.defendingPlayerOf(gameData, entry);
        return defendingPlayerId != null ? defendingPlayerId
                : gameQueryService.defendingPlayerOfAttackTarget(gameData, entry.getTargetId());
    }
}
