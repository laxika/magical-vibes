package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A player chooses two colors, or up to two, as a permanent enters, one pick at a time: each pick asks again until
 * the second color (or "DONE", for up to two) is chosen. The colors are then recorded on the permanent and its enter
 * abilities run; state-based actions are checked before the game goes on, since a color can immediately make a
 * state trigger's condition true.
 */
@Component
@RequiredArgsConstructor
public class EnterColorsContinuation implements ListChoiceContinuation<ChoiceContext> {

    private static final String DONE = "DONE";

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final StateBasedActionService stateBasedActionService;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.ChooseTwoColorsOnEnterChoice.class,
                ChoiceContext.ChooseUpToTwoColorsOnEnterChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        List<CardColor> alreadyChosen = switch (context) {
            case ChoiceContext.ChooseTwoColorsOnEnterChoice choice -> choice.chosen();
            case ChoiceContext.ChooseUpToTwoColorsOnEnterChoice choice -> choice.chosen();
            default -> throw new IllegalStateException("Not an enter-with-colors choice: " + context);
        };
        boolean done = context instanceof ChoiceContext.ChooseUpToTwoColorsOnEnterChoice && DONE.equals(answer.key());
        if (!done && alreadyChosen.contains(CardColor.valueOf(answer.key()))) {
            throw new IllegalArgumentException("Color was already chosen");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        String chosenValue = answer.key();
        return switch (context) {
            case ChoiceContext.ChooseTwoColorsOnEnterChoice ctx -> {
                List<CardColor> chosen = new ArrayList<>(ctx.chosen());
                chosen.add(CardColor.valueOf(chosenValue));
                if (chosen.size() < 2) {
                    playerInputService.beginTwoColorsOnEnterChoice(gameData, player.getId(), ctx.permanentId(),
                            ctx.etbTargetId(), chosen);
                    yield Epilogue.PUBLISH_STATE;
                }
                yield enterWithColors(gameData, player, ctx.permanentId(), ctx.etbTargetId(), chosen, false);
            }
            case ChoiceContext.ChooseUpToTwoColorsOnEnterChoice ctx -> {
                List<CardColor> chosen = new ArrayList<>(ctx.chosen());
                boolean done = DONE.equals(chosenValue);
                if (!done) {
                    chosen.add(CardColor.valueOf(chosenValue));
                }
                if (!done && chosen.size() < 2) {
                    playerInputService.beginUpToTwoColorsOnEnterChoice(gameData, player.getId(), ctx.permanentId(),
                            ctx.etbTargetId(), ctx.allowedColors(), chosen);
                    yield Epilogue.PUBLISH_STATE;
                }
                yield enterWithColors(gameData, player, ctx.permanentId(), ctx.etbTargetId(), chosen, true);
            }
            default -> throw new IllegalStateException("Not an enter-with-colors choice: " + context);
        };
    }

    private Epilogue enterWithColors(GameData gameData, Player player, UUID permanentId,
                                     UUID etbTargetId, List<CardColor> chosen, boolean upToTwo) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
        if (permanent != null) {
            if (upToTwo) {
                permanent.setChosenColor(null);
            }
            permanent.setChosenColors(chosen);
            if (upToTwo && chosen.size() == 1) {
                permanent.setChosenColor(chosen.getFirst());
            }
            permanent.setChosenColorChoiceMade(true);
            String chosenText = chosen.isEmpty() ? "no colors" : chosen.stream()
                    .map(color -> color.name().toLowerCase())
                    .reduce((first, second) -> first + " and " + second)
                    .orElseThrow();
            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " chooses "
                    + chosenText + " for ", permanent.getCard(), "."));
            battlefieldEntryService.processCreatureETBEffects(gameData, player.getId(), permanent.getCard(),
                    etbTargetId, false);
        }
        stateBasedActionService.performStateBasedActions(gameData);
        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
