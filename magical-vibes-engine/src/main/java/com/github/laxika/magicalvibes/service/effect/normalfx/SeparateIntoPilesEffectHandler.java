package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PendingPileStep;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.SeparateIntoPilesEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Resolves {@link SeparateIntoPilesEffect}: for each group its separator (the effect's controller, the player the
 * effect's separator names, or the player who controls the group's permanents) separates the objects into two piles (a
 * multi-permanent or multi-graveyard choice of Pile 1, the rest forming Pile 2; either may be empty, CR 700.3d), then
 * the group's chooser picks one (Yes = Pile 1). When each player separates their own, every group is separated, in
 * APNAP order, before any pile is chosen (CR 608.2e). Nothing moves (CR 700.3c). The step pauses at its end on these
 * choices, carried by {@link PendingPileStep}, and records {@link StepKind#CHOOSE} once the last pile is chosen: the chosen piles' permanents and their controllers, or
 * cards, their owners and the stay (in a graveyard or in exile) each was chosen in. The log and prompts name a
 * face-down permanent only as its public description (CR 708.2).
 */
@Component
@RequiredArgsConstructor
public class SeparateIntoPilesEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final SubjectResolutionService subjectResolutionService;
    private final PlayerInputService playerInputService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SeparateIntoPilesEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var separate = (SeparateIntoPilesEffect) effect;
        UUID chooserId = separate.chooser() == null ? null
                : subjectResolutionService.player(gameData, entry, effect, separate.chooser());
        UUID separatorId = separate.separator() == null ? entry.getControllerId()
                : subjectResolutionService.player(gameData, entry, effect, separate.separator());
        entry.recordStep(StepKind.CHOOSE, StepOutcome.NONE);
        List<PendingPileStep.Group> groups = new ArrayList<>();
        if (separate.permanents() != null) {
            var set = (PermanentSubject.ControlledBy) separate.permanents();
            List<Permanent> separated = subjectResolutionService.permanents(gameData, entry, effect, set);
            for (UUID playerId : subjectResolutionService.players(gameData, entry, effect, set.players())) {
                List<UUID> theirs = separated.stream()
                        .map(Permanent::getId)
                        .filter(id -> playerId.equals(gameQueryService.findPermanentController(gameData, id)))
                        .toList();
                if (theirs.isEmpty()) {
                    logNothingToSeparate(gameData, playerId, separate);
                } else if (separate.separatedByTheirControllers()) {
                    groups.add(new PendingPileStep.Group(playerId, chooserId, theirs));
                } else {
                    groups.add(new PendingPileStep.Group(separatorId, playerId, theirs));
                }
            }
        } else {
            List<UUID> cardIds = subjectResolutionService.cards(gameData, entry, effect, separate.cards()).stream()
                    .map(Card::getId)
                    .toList();
            if (cardIds.isEmpty()) {
                logNothingToSeparate(gameData, entry.getControllerId(), separate);
            } else if (chooserId != null) {
                groups.add(new PendingPileStep.Group(separatorId, chooserId, cardIds));
            }
        }
        groups.removeIf(group -> group.separatorId() == null || group.chooserId() == null);
        if (groups.isEmpty()) {
            return;
        }
        gameData.recordPileGroupingOrGuess(entry);
        askSeparation(gameData, entry, PendingPileStep.separating(separate, groups.getFirst(),
                groups.subList(1, groups.size()), List.of(), List.of()));
    }

    /**
     * The separator has chosen Pile 1 among the group; the rest is Pile 2. The next group is separated when each
     * player separates their own; otherwise, or after the last separation, the first pile still to be chosen is asked
     * for.
     */
    public void completeSeparation(GameData gameData, List<UUID> pile1Selection) {
        PendingPileStep state = gameData.pollPendingInteraction(PendingPileStep.class);
        Set<UUID> selected = new HashSet<>(pile1Selection);
        List<UUID> pile1 = state.group().objectIds().stream().filter(selected::contains).toList();
        List<UUID> pile2 = state.group().objectIds().stream().filter(id -> !selected.contains(id)).toList();

        var log = GameLog.builder().text(gameData.playerIdToName.get(state.group().separatorId()) + " separates "
                + state.effect().label() + " into two piles. Pile 1: ");
        appendPile(gameData, state, log, pile1);
        log.text(". Pile 2: ");
        appendPile(gameData, state, log, pile2);
        gameLogService.append(gameData, log.text(".").build());

        List<PendingPileStep.Separation> awaitingChoice = new ArrayList<>(state.awaitingChoice());
        awaitingChoice.add(new PendingPileStep.Separation(state.group(), pile1, pile2));
        if (state.effect().separatedByTheirControllers() && !state.laterGroups().isEmpty()) {
            askSeparation(gameData, gameData.pendingEffectResolutionEntry, PendingPileStep.separating(state.effect(),
                    state.laterGroups().getFirst(), state.laterGroups().subList(1, state.laterGroups().size()),
                    awaitingChoice, state.chosenBefore()));
            return;
        }
        askChoice(gameData, PendingPileStep.choosing(state.effect(), awaitingChoice.getFirst(), state.laterGroups(),
                awaitingChoice.subList(1, awaitingChoice.size()), state.chosenBefore()));
    }

    /**
     * The chooser has chosen a pile ({@code pile1}: Pile 1). The next separated group's pile is asked for, or the next
     * group is separated, or the chosen piles are the step's result.
     */
    public void completePileChoice(GameData gameData, boolean pile1) {
        PendingPileStep state = gameData.pollPendingInteraction(PendingPileStep.class);
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(state.group().chooserId())
                + " chooses " + (pile1 ? "Pile 1" : "Pile 2") + "."));
        List<UUID> chosen = new ArrayList<>(state.chosenBefore());
        chosen.addAll(pile1 ? state.pile1Ids() : state.pile2Ids());
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        if (!state.awaitingChoice().isEmpty()) {
            askChoice(gameData, PendingPileStep.choosing(state.effect(), state.awaitingChoice().getFirst(),
                    state.laterGroups(), state.awaitingChoice().subList(1, state.awaitingChoice().size()), chosen));
            return;
        }
        if (!state.laterGroups().isEmpty()) {
            askSeparation(gameData, entry, PendingPileStep.separating(state.effect(), state.laterGroups().getFirst(),
                    state.laterGroups().subList(1, state.laterGroups().size()), List.of(), chosen));
            return;
        }
        if (entry != null) {
            record(gameData, entry, state.effect(), chosen);
        }
    }

    private void askSeparation(GameData gameData, StackEntry entry, PendingPileStep state) {
        gameData.queueInteraction(state);
        SeparateIntoPilesEffect separate = state.effect();
        String label = separate.label();
        String whose = separate.permanents() == null ? ""
                : separate.separatedByTheirControllers() ? " you control"
                : " " + gameData.playerIdToName.get(state.group().chooserId()) + " controls";
        GameText prompt = GameText.builder().ref(FaceDownVisibility.ref(gameData, entry))
                .text(" — separate the " + label + whose + " into two piles. Select " + label
                        + " for Pile 1 (unselected form Pile 2).").build();
        UUID separatorId = state.group().separatorId();
        List<UUID> ids = state.group().objectIds();
        if (separate.permanents() != null) {
            // Separating into piles chooses no permanent, so one that can't be chosen still goes into a pile.
            playerInputService.beginRuleMultiPermanentChoice(gameData, separatorId, ids, ids.size(),
                    new com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext.PileSeparation(), prompt);
            return;
        }
        List<Card> cards = ids.stream()
                .map(id -> separatedCard(gameData, id))
                .filter(card -> card != null)
                .toList();
        playerInputService.beginMultiGraveyardChoice(gameData, separatorId, cards, cards.size(), prompt);
    }

    /** Asks the group's chooser for one of its piles; another player's piles are named as theirs. */
    private void askChoice(GameData gameData, PendingPileStep state) {
        gameData.queueInteraction(state);
        String whose = state.effect().separatedByTheirControllers()
                ? "one of " + gameData.playerIdToName.get(state.group().separatorId()) + "'s piles" : "a pile";
        GameText prompt = GameText.builder().text("Choose " + whose + ". Yes = Pile 1 (")
                .append(describePile(gameData, state, state.pile1Ids())).text("), No = Pile 2 (")
                .append(describePile(gameData, state, state.pile2Ids())).text(").").build();
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(null, state.group().chooserId(), List.of(),
                prompt));
        playerInputService.processNextMayAbility(gameData);
    }

    private void record(GameData gameData, StackEntry entry, SeparateIntoPilesEffect separate, List<UUID> chosen) {
        List<UUID> objectIds = new ArrayList<>();
        List<UUID> playerIds = new ArrayList<>();
        List<MovedCard> moved = new ArrayList<>();
        for (UUID id : chosen) {
            UUID playerId;
            if (separate.permanents() != null) {
                if (gameQueryService.findPermanentById(gameData, id) == null) {
                    continue;
                }
                playerId = gameQueryService.findPermanentController(gameData, id);
            } else if (gameQueryService.findCardInGraveyardById(gameData, id) != null) {
                playerId = gameQueryService.findGraveyardOwnerById(gameData, id);
                moved.add(gameData.boundToStay(new MovedCard(id, id, Zone.GRAVEYARD, playerId)));
            } else {
                ExiledCardEntry exiled = gameData.findExiledCard(id);
                if (exiled == null) {
                    continue;
                }
                playerId = exiled.ownerId();
                moved.add(gameData.boundToStay(new MovedCard(id, id, Zone.EXILE, playerId)));
            }
            objectIds.add(id);
            if (playerId != null && !playerIds.contains(playerId)) {
                playerIds.add(playerId);
            }
        }
        if (!objectIds.isEmpty()) {
            entry.recordStep(StepKind.CHOOSE, moved.isEmpty() ? StepOutcome.ofObjects(objectIds, playerIds)
                    : StepOutcome.ofObjects(objectIds, playerIds, moved));
        }
    }

    /** The separated card {@code id} in a graveyard or in exile; {@code null} once it has left both. */
    private Card separatedCard(GameData gameData, UUID id) {
        Card card = gameQueryService.findCardInGraveyardById(gameData, id);
        if (card != null) {
            return card;
        }
        ExiledCardEntry exiled = gameData.findExiledCard(id);
        return exiled == null ? null : exiled.card();
    }

    private void logNothingToSeparate(GameData gameData, UUID playerId, SeparateIntoPilesEffect separate) {
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(playerId) + " has no "
                + separate.label() + " to separate."));
    }

    private void appendPile(GameData gameData, PendingPileStep state, GameLog.Builder log, List<UUID> pile) {
        if (pile.isEmpty()) {
            log.text("empty");
            return;
        }
        boolean first = true;
        for (UUID id : pile) {
            if (!first) {
                log.text(", ");
            }
            first = false;
            if (state.effect().permanents() != null) {
                Permanent permanent = gameQueryService.findPermanentById(gameData, id);
                if (permanent == null) {
                    log.text("a permanent");
                } else {
                    log.ref(FaceDownVisibility.ref(gameData, permanent));
                }
            } else {
                Card card = separatedCard(gameData, id);
                if (card == null) {
                    log.text("a card");
                } else {
                    log.card(card);
                }
            }
        }
    }

    /** The objects of a pile, each as a reference, so a face-down one is named only to a player who may look at it. */
    private GameText describePile(GameData gameData, PendingPileStep state, List<UUID> pile) {
        if (pile.isEmpty()) {
            return GameText.plain("empty");
        }
        List<GameText.ObjectRef> refs = new ArrayList<>();
        for (UUID id : pile) {
            if (state.effect().permanents() != null) {
                Permanent permanent = gameQueryService.findPermanentById(gameData, id);
                if (permanent != null) {
                    refs.add(FaceDownVisibility.ref(gameData, permanent));
                }
            } else {
                Card card = separatedCard(gameData, id);
                if (card != null) {
                    refs.add(FaceDownVisibility.ref(gameData, card));
                }
            }
        }
        return GameText.join(refs, ", ", "");
    }
}
