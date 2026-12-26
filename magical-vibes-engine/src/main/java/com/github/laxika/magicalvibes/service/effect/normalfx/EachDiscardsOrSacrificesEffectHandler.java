package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.DiscardFollowUp;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PlayersAsked;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DepartPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.EachDiscardsOrSacrificesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.replacement.MoveOutcome;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AsksDeathReplacementsFirst;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Asks each player whether they discard a card or sacrifice a permanent, and which ({@link PlayersAsked} on the entry),
 * then asks the CR 616.1 questions of the permanents to be sacrificed. Until then nothing has changed, so the effect can
 * stop for them and be resolved again. The discards and the sacrifices are then the entry's next two steps: the discards
 * go first, while every chosen permanent is still on the battlefield, so a replacement of one being sacrificed still
 * applies to them, and the sacrifices follow with the answers already given.
 */
@Component
@RequiredArgsConstructor
public class EachDiscardsOrSacrificesEffectHandler implements NormalEffectHandlerBean, AsksDeathReplacementsFirst {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PlayerInputService playerInputService;
    private final DestructionSupport destructionSupport;
    private final GameQueryService gameQueryService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EachDiscardsOrSacrificesEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        int index = entry.getResolvingEffectIndex();
        PlayersAsked asked = entry.playersAsked(index);
        if (asked == null) {
            List<UUID> players = subjectResolutionService.players(gameData, entry, effect,
                    ((EachDiscardsOrSacrificesEffect) effect).players());
            entry.setProgress(PlayersAsked.asking(index, SubjectResolutionService.apnapOrder(gameData).stream()
                    .filter(players::contains).toList()));
        } else {
            entry.setProgress(asked.among(gameData.playerIds));
        }
        while (entry.playersAsked(index).current() != null) {
            UUID playerId = entry.playersAsked(index).current();
            List<Integer> discardable = discardableIndices(gameData, entry, playerId);
            List<UUID> sacrificeable = sacrificeablePermanentIds(gameData, entry, playerId);
            if (discardable.isEmpty() && sacrificeable.isEmpty()) {
                entry.setProgress(entry.playersAsked(index).skipped());
            } else if (!discardable.isEmpty() && !sacrificeable.isEmpty()) {
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                        playerId, null, null, new ChoiceContext.DiscardOrSacrificeChoice(playerId),
                        List.of(option(ChoiceContext.DiscardOrSacrificeChoice.SACRIFICE),
                                option(ChoiceContext.DiscardOrSacrificeChoice.DISCARD)),
                        GameText.builder().ref(FaceDownVisibility.ref(gameData, entry))
                                .text(" — sacrifice a permanent or discard a card.").build()));
                return;
            } else if (askWhich(gameData, entry, index, !discardable.isEmpty())) {
                return;
            }
        }
        actTogether(gameData, entry, index, entry.playersAsked(index));
    }

    private static ChoiceOption option(String key) {
        return new ChoiceOption(key, GameText.plain(key));
    }

    /**
     * The player the parked effect asks chose to discard a card ({@code discard}) or to sacrifice a permanent, and is
     * asked which. Returns whether they are: a lone permanent is chosen unasked.
     */
    public boolean askWhichAfterChoosing(GameData gameData, boolean discard) {
        return askWhich(gameData, gameData.pendingEffectResolutionEntry, gameData.pendingEffectResolutionIndex, discard);
    }

    private boolean askWhich(GameData gameData, StackEntry entry, int index, boolean discard) {
        UUID playerId = entry.playersAsked(index).current();
        if (discard) {
            playerInputService.beginDiscardChoice(gameData, playerId, discardableIndices(gameData, entry, playerId),
                    "Choose a card to discard.", 1, DiscardFollowUp.naming(List.of()));
            return true;
        }
        List<UUID> permanentIds = sacrificeablePermanentIds(gameData, entry, playerId);
        if (permanentIds.size() == 1) {
            entry.answerPlayersAsked(index, new PlayersAsked.Permanents(playerId, permanentIds));
            return false;
        }
        playerInputService.beginPermanentChoice(gameData, playerId, permanentIds,
                new PermanentChoiceContext.PlayersAskedPermanent(playerId),
                GameText.builder().ref(FaceDownVisibility.ref(gameData, entry))
                        .text(" — choose a permanent to sacrifice.").build());
        return true;
    }

    /** Every player has chosen: once the death replacements are chosen too, the discards and sacrifices are next. */
    private void actTogether(GameData gameData, StackEntry entry, int index, PlayersAsked asked) {
        List<Permanent> sacrificed = asked.answers(PlayersAsked.Permanents.class).stream()
                .flatMap(chosen -> chosen.permanentIds().stream())
                .map(permanentId -> gameQueryService.findPermanentById(gameData, permanentId))
                .filter(Objects::nonNull)
                .toList();
        destructionSupport.askDeathReplacementsBeforeSacrifice(gameData, sacrificed);
        Map<UUID, MoveOutcome> settled = new LinkedHashMap<>();
        for (Permanent permanent : sacrificed) {
            MoveOutcome outcome = gameData.chosenDeathReplacementsForRerun.get(permanent.getId());
            if (outcome != null) {
                settled.put(permanent.getId(), outcome);
            }
        }
        entry.endProgress(index);
        gameData.rerunCurrentEffectAfterInteraction = false;
        entry.recordStep(StepKind.CHOOSE, cardsInHands(asked.answers(PlayersAsked.Cards.class)));
        entry.insertEffectsToResolve(index + 1, List.of(
                new DiscardCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                new DepartPermanentsEffect(StepDepartureSupport.sacrifices(
                        sacrificed.stream().map(Permanent::getId).toList()), settled)));
    }

    private static StepOutcome cardsInHands(List<PlayersAsked.Cards> chosen) {
        List<MovedCard> cards = new ArrayList<>();
        chosen.forEach(choice -> choice.cardIds().forEach(cardId ->
                cards.add(new MovedCard(cardId, cardId, Zone.HAND, choice.playerId()))));
        return cards.isEmpty() ? StepOutcome.NONE : StepOutcome.ofObjects(
                cards.stream().map(MovedCard::cardId).toList(),
                chosen.stream().map(PlayersAsked.Cards::playerId).toList(), cards);
    }

    private List<UUID> sacrificeablePermanentIds(GameData gameData, StackEntry entry, UUID playerId) {
        return gameQueryService.canEffectCauseSacrifice(gameData, playerId, entry.getControllerId())
                ? destructionSupport.collectPermanentIds(gameData, playerId,
                permanent -> !gameQueryService.cantBeChosenToSacrifice(gameData, permanent))
                : List.of();
    }

    /** Positions in the player's hand of the cards they can be made to discard. */
    private List<Integer> discardableIndices(GameData gameData, StackEntry entry, UUID playerId) {
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        return !playerId.equals(entry.getControllerId()) && gameQueryService.isDiscardPrevented(gameData, playerId)
                ? List.of() : IntStream.range(0, hand.size()).boxed().toList();
    }
}
