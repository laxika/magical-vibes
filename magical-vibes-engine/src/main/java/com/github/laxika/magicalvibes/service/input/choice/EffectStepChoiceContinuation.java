package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.UnlockControlledRoomDoorEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.VentureIntoDungeonEffectHandler;
import com.github.laxika.magicalvibes.service.input.LibraryChoiceHandlerService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * A choice one step of an effect or a turn step asks, which that step then carries on with:
 * <ul>
 *   <li>where the cards a library look held out go (battlefield or hand); the resolution resumes and ends itself
 *       ({@link Epilogue#NONE});</li>
 *   <li>the dungeon to venture into or its next room, whose room ability is put on the stack
 *       ({@link Epilogue#SBA_MAY_THEN_AUTO_PASS});</li>
 *   <li>the Room door to unlock (or lock) ({@link Epilogue#MAY_THEN_AUTO_PASS}); the door must still be available;</li>
 *   <li>Storage Matrix's permanent type, after which the paused untap step goes on ({@link Epilogue#NONE}).</li>
 * </ul>
 */
@Slf4j
@Component
public class EffectStepChoiceContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final GameLogService gameLogService;
    private final TurnProgressionService turnProgressionService;
    private final UnlockControlledRoomDoorEffectHandler unlockControlledRoomDoorEffectHandler;
    private final ObjectProvider<VentureIntoDungeonEffectHandler> ventureHandler;
    private final ObjectProvider<LibraryChoiceHandlerService> libraryChoiceHandlerService;

    /** The venture handler and the library choices are looked up when an answer comes: they depend on the input. */
    public EffectStepChoiceContinuation(GameLogService gameLogService, TurnProgressionService turnProgressionService,
                                        UnlockControlledRoomDoorEffectHandler unlockControlledRoomDoorEffectHandler,
                                        ObjectProvider<VentureIntoDungeonEffectHandler> ventureHandler,
                                        ObjectProvider<LibraryChoiceHandlerService> libraryChoiceHandlerService) {
        this.gameLogService = gameLogService;
        this.turnProgressionService = turnProgressionService;
        this.unlockControlledRoomDoorEffectHandler = unlockControlledRoomDoorEffectHandler;
        this.ventureHandler = ventureHandler;
        this.libraryChoiceHandlerService = libraryChoiceHandlerService;
    }

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.HeldCardsZoneChoice.class, ChoiceContext.VentureChoice.class,
                ChoiceContext.UnlockRoomDoorChoice.class, ChoiceContext.StorageMatrixUntapChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        switch (context) {
            case ChoiceContext.UnlockRoomDoorChoice door ->
                    unlockControlledRoomDoorEffectHandler.checkChoice(gameData, answer.key(), door);
            case ChoiceContext.StorageMatrixUntapChoice ignored -> untapFilter(answer.key());
            default -> {
            }
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        return switch (context) {
            case ChoiceContext.HeldCardsZoneChoice held -> {
                libraryChoiceHandlerService.getObject().completeHeldCardsZoneChoice(gameData, player, held,
                        answer.key());
                yield Epilogue.NONE;
            }
            case ChoiceContext.VentureChoice venture -> {
                ventureHandler.getObject().completeChoice(gameData, venture, answer.key());
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS;
            }
            case ChoiceContext.UnlockRoomDoorChoice door -> {
                unlockControlledRoomDoorEffectHandler.completeChoice(gameData, answer.key(), door);
                yield Epilogue.MAY_THEN_AUTO_PASS;
            }
            case ChoiceContext.StorageMatrixUntapChoice storageMatrix -> {
                untapOnlyChosenType(gameData, answer.key(), storageMatrix);
                yield Epilogue.NONE;
            }
            default -> throw new IllegalStateException("Not an effect step's choice: " + context);
        };
    }

    /** The permanents of the type Storage Matrix's answer {@code typeName} names. */
    private static PermanentPredicate untapFilter(String typeName) {
        return switch (typeName) {
            case "ARTIFACT" -> new PermanentIsArtifactPredicate();
            case "CREATURE" -> new PermanentIsCreaturePredicate();
            case "LAND" -> new PermanentIsLandPredicate();
            default -> throw new IllegalArgumentException("Invalid Storage Matrix untap choice: " + typeName);
        };
    }

    private void untapOnlyChosenType(GameData gameData, String typeName, ChoiceContext.StorageMatrixUntapChoice ctx) {
        PermanentPredicate restrict = untapFilter(typeName);
        String playerName = gameData.playerIdToName.get(ctx.playerId());
        String logEntry = playerName + " chooses " + typeName.toLowerCase() + " (Storage Matrix): only "
                + typeName.toLowerCase() + " permanents untap this step.";
        gameLogService.append(gameData, GameLog.text(logEntry));
        log.info("Game {} - {} chooses {} for Storage Matrix untap", gameData.id, playerName, typeName);

        turnProgressionService.resumeStorageMatrixUntap(gameData, ctx.playerId(), restrict);
    }
}
