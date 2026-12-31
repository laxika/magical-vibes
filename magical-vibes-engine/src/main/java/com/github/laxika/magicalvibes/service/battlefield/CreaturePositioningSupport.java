package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Keeps creature order fixed while positioning applies, and obtains new creatures' positions.
 *
 * <p>An entering creature's slot is chosen before it enters, after its other as-enters choices (devour last),
 * and it is inserted at that slot among its controller's creatures; noncreature permanents are not neighbours.
 * A creature that changes controller gets the same choice, one creature at a time.
 */
@Component
@RequiredArgsConstructor
public class CreaturePositioningSupport {
    private final GameQueryService gameQueryService;
    @Lazy private final InteractionHandlerRegistry interactionHandlerRegistry;

    public boolean beginEntryChoice(GameData gameData, BattlefieldEntryRequest request) {
        Permanent entering = request.permanent();
        if (entering.getChosenCreaturePosition() != null || !anyPrintsPositioning(gameData, entering)) return false;
        // Both questions in one scope, which assembles each creature's characteristics once: this runs for every
        // permanent that enters.
        List<Permanent> creatures = new ArrayList<>();
        boolean positioning = gameQueryService.withQueryScope(gameData, () -> {
            creatures.addAll(creatureLine(gameData, request.controllerId(), entering.getId()));
            return creatures.stream().anyMatch(p -> hasPositioning(gameData, p));
        });
        if (creatures.isEmpty()) return false;
        positioning |= !entering.isFaceDown()
                && entering.getCard().hasKeyword(Keyword.POSITIONING)
                && !gameQueryService.hasLostPrintedAbilitiesAsEntering(gameData, request.controllerId(), entering);
        if (!positioning
                || !gameQueryService.entersAsCreature(gameData, request.controllerId(), entering)) return false;
        begin(gameData, request.controllerId(), entering, creatures, request);
        return true;
    }

    public void onControlChange(GameData gameData, UUID controllerId, Permanent permanent) {
        if (!gameQueryService.isCreature(gameData, permanent)) return;
        List<Permanent> creatures = creatureLine(gameData, controllerId, permanent.getId());
        if (creatures.isEmpty() || (!hasPositioning(gameData, permanent)
                && creatures.stream().noneMatch(p -> hasPositioning(gameData, p)))) return;
        permanent.setChosenCreaturePosition(null);
        permanent.setCreaturePositionPending(true);
        beginNextControlChoice(gameData);
    }

    public void beginNextControlChoice(GameData gameData) {
        if (gameData.interaction.isAwaitingInput()) return;
        for (var battlefield : gameData.playerBattlefields.entrySet()) {
            for (Permanent permanent : battlefield.getValue()) {
                if (!permanent.isCreaturePositionPending()) continue;
                List<Permanent> creatures = creatureLine(gameData, battlefield.getKey(), permanent.getId());
                if (creatures.isEmpty()) {
                    permanent.setCreaturePositionPending(false);
                    continue;
                }
                begin(gameData, battlefield.getKey(), permanent, creatures, null);
                return;
            }
        }
    }

    /**
     * Refuses {@code answer} to {@code choice} unless it is one of the offered positions and the creature to
     * position is still there (held in its entry, or on the battlefield). Changes nothing.
     */
    public void validateChoice(GameData gameData, ChoiceContext.CreaturePositionChoice choice, String answer) {
        if (choice.options().indexOf(answer) < 0) throw new IllegalArgumentException("Invalid creature position");
        if (positionedPermanent(gameData, choice) == null) {
            throw new IllegalStateException("The creature is no longer on the battlefield");
        }
    }

    /**
     * Records the position {@code answer} picks, an answer {@link #validateChoice} accepted, after the prompt was
     * cleared. A creature already on the battlefield moves there now and the next creature waiting for a position is
     * asked; an entering creature's held entry is returned for its caller to go on with ({@code null} otherwise).
     */
    public BattlefieldEntryRequest completeChoice(GameData gameData, ChoiceContext.CreaturePositionChoice choice,
                                                  String answer) {
        Permanent permanent = positionedPermanent(gameData, choice);
        permanent.setChosenCreaturePosition(choice.options().indexOf(answer));
        permanent.setCreaturePositionPending(false);
        if (choice.request() == null) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
            applyChosenPosition(gameData, controllerId, permanent);
            beginNextControlChoice(gameData);
        }
        return choice.request();
    }

    private Permanent positionedPermanent(GameData gameData, ChoiceContext.CreaturePositionChoice choice) {
        return choice.request() == null
                ? gameQueryService.findPermanentById(gameData, choice.permanentId()) : choice.request().permanent();
    }

    public void applyChosenPosition(GameData gameData, UUID controllerId, Permanent permanent) {
        if (permanent.getChosenCreaturePosition() == null) return;
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null || !battlefield.remove(permanent)) return;
        int slot = permanent.getChosenCreaturePosition();
        int creatures = 0;
        int insertion = battlefield.size();
        for (int index = 0; index < battlefield.size(); index++) {
            if (!gameQueryService.isCreature(gameData, battlefield.get(index))) continue;
            if (creatures++ == slot) {
                insertion = index;
                break;
            }
        }
        battlefield.add(insertion, permanent);
    }

    /**
     * Whether {@code entering}, a permanent on the battlefield or one entering with it has positioning printed. No
     * effect grants the ability to a permanent that hasn't it, so without one there is no line to take a place in, and
     * nothing about the many permanents that enter has to be worked out.
     */
    private static boolean anyPrintsPositioning(GameData gameData, Permanent entering) {
        return printsPositioning(entering)
                || gameData.anyPermanentMatches(CreaturePositioningSupport::printsPositioning)
                || gameData.pendingBattlefieldEntryBatch != null
                && gameData.pendingBattlefieldEntryBatch.ready().stream()
                .anyMatch(candidate -> candidate.preparedPermanent() != null
                        && printsPositioning(candidate.preparedPermanent()));
    }

    private static boolean printsPositioning(Permanent permanent) {
        return permanent.getCard().hasKeyword(Keyword.POSITIONING);
    }

    private boolean hasPositioning(GameData gameData, Permanent permanent) {
        return gameQueryService.isCreature(gameData, permanent)
                && gameQueryService.hasKeyword(gameData, permanent, Keyword.POSITIONING);
    }

    private List<Permanent> creatureLine(GameData gameData, UUID controllerId, UUID excludedId) {
        List<Permanent> creatures = new ArrayList<>(gameData.playerBattlefields.getOrDefault(controllerId, List.of())
                .stream().filter(p -> !p.getId().equals(excludedId) && gameQueryService.isCreature(gameData, p)).toList());
        var batch = gameData.pendingBattlefieldEntryBatch;
        if (batch != null) {
            for (var candidate : batch.ready()) {
                Permanent prepared = candidate.preparedPermanent();
                if (!candidate.controllerId().equals(controllerId) || prepared == null
                        || prepared.getId().equals(excludedId) || !gameQueryService.isCreature(gameData, prepared)) continue;
                int position = prepared.getChosenCreaturePosition() == null ? creatures.size()
                        : Math.min(prepared.getChosenCreaturePosition(), creatures.size());
                creatures.add(position, prepared);
            }
        }
        return creatures;
    }

    private void begin(GameData gameData, UUID controllerId, Permanent permanent, List<Permanent> creatures,
                       BattlefieldEntryRequest request) {
        // Each position is keyed by its index; a face-down creature in the line is named only to who may look at it
        // (CR 708.6), and the numbers keep the creatures apart for everyone else.
        List<GameText> labels = new ArrayList<>();
        labels.add(GameText.builder().text("Left of ").append(label(gameData, creatures, 0)).build());
        for (int i = 1; i < creatures.size(); i++) {
            labels.add(GameText.builder().text("Between ").append(label(gameData, creatures, i - 1)).text(" and ")
                    .append(label(gameData, creatures, i)).build());
        }
        labels.add(GameText.builder().text("Right of ").append(label(gameData, creatures, creatures.size() - 1))
                .build());
        List<String> keys = new ArrayList<>();
        List<ChoiceOption> options = new ArrayList<>();
        for (int i = 0; i < labels.size(); i++) {
            keys.add(String.valueOf(i));
            options.add(new ChoiceOption(String.valueOf(i), labels.get(i)));
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(controllerId, null, null,
                new ChoiceContext.CreaturePositionChoice(request, permanent.getId(), keys), options,
                GameText.builder().text("Choose a position for ").ref(FaceDownVisibility.ref(gameData, permanent))
                        .text(".").build()));
    }

    private GameText label(GameData gameData, List<Permanent> creatures, int index) {
        return GameText.builder().ref(FaceDownVisibility.ref(gameData, creatures.get(index)))
                .text(" (" + (index + 1) + ")").build();
    }
}
