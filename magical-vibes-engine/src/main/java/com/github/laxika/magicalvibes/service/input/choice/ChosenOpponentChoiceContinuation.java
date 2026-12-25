package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CardPileDisposition;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingBendOrBreak;
import com.github.laxika.magicalvibes.model.PendingPileSeparation;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.BendOrBreakEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChosenOpponentSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.DawnbreakReclaimerEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.MemoriesReturningEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ReturnCardFromGraveyardToHandOfOpponentsChoiceEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ToymakersTrapEffectHandler;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * The opponent a resolving effect or an entering permanent asks its controller to choose, and what that opponent then
 * does or gets:
 * <ul>
 *   <li>goes on with a resolution's "an opponent" follow-up, whose continuation names the epilogue;</li>
 *   <li>guesses Toymaker's Trap's number ({@link Epilogue#FINISH} unless the guess is asked, then
 *       {@link Epilogue#NONE});</li>
 *   <li>is the opponent Dawnbreak Reclaimer's parked ability goes on with ({@link Epilogue#FINISH});</li>
 *   <li>chooses a creature type for a permanent entering under the controller, makes the next pick of Memories
 *       Returning, Mausoleum Turnkey's card choice, Bend or Break's pile choice or a Curator's pile separation: each
 *       begins that next prompt or ends its own flow ({@link Epilogue#NONE}).</li>
 * </ul>
 * The creature type, the Bend or Break piles and the pile separation are refused (the prompt stays) when what they need
 * is no longer there.
 */
@Component
@RequiredArgsConstructor
public class ChosenOpponentChoiceContinuation implements PermanentChoiceContinuation<PermanentChoiceContext> {

    private final ToymakersTrapEffectHandler toymakersTrapHandler;
    private final MemoriesReturningEffectHandler memoriesReturningHandler;
    private final ReturnCardFromGraveyardToHandOfOpponentsChoiceEffectHandler mausoleumTurnkeyHandler;
    private final BendOrBreakEffectHandler bendOrBreakHandler;
    private final DawnbreakReclaimerEffectHandler dawnbreakReclaimerHandler;
    private final ChosenOpponentSupport chosenOpponentSupport;
    private final PlayerInputService playerInputService;

    @Override
    public Set<Class<? extends PermanentChoiceContext>> contextTypes() {
        return Set.of(PermanentChoiceContext.ToymakersTrapOpponentChoice.class,
                PermanentChoiceContext.ChooseOpponentForSubtype.class,
                PermanentChoiceContext.ChooseOpponentThen.class,
                PermanentChoiceContext.MemoriesReturningOpponentChoice.class,
                PermanentChoiceContext.MausoleumTurnkeyOpponentChoice.class,
                PermanentChoiceContext.BendOrBreakOpponentChoice.class,
                PermanentChoiceContext.DawnbreakReclaimerOpponentChoice.class,
                PermanentChoiceContext.CuratorOpponentChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext context, UUID opponentId) {
        switch (context) {
            case PermanentChoiceContext.ChooseOpponentForSubtype ctx -> {
                if (!gameData.playerIds.contains(opponentId) || opponentId.equals(ctx.controllerId())) {
                    throw new IllegalStateException("Choose an opponent");
                }
            }
            case PermanentChoiceContext.BendOrBreakOpponentChoice ignored -> {
                if (gameData.peekPendingInteraction(PendingBendOrBreak.class) == null) {
                    throw new IllegalStateException("No pending Bend or Break opponent choice");
                }
            }
            case PermanentChoiceContext.CuratorOpponentChoice ignored -> {
                if (gameData.peekPendingInteraction(PendingPileSeparation.class) == null) {
                    throw new IllegalStateException("No pending pile separation opponent choice");
                }
            }
            default -> {
            }
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID opponentId) {
        switch (context) {
            case PermanentChoiceContext.ChooseOpponentThen ctx -> {
                return chosenOpponentSupport.complete(gameData, opponentId, ctx);
            }
            case PermanentChoiceContext.ToymakersTrapOpponentChoice ctx -> {
                toymakersTrapHandler.completeOpponentChoice(gameData, opponentId, ctx);
                return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.FINISH;
            }
            case PermanentChoiceContext.DawnbreakReclaimerOpponentChoice ignored -> {
                dawnbreakReclaimerHandler.completeOpponentChoice(gameData, opponentId);
                return Epilogue.FINISH;
            }
            default -> {
                beginNextPrompt(gameData, context, opponentId);
                return Epilogue.NONE;
            }
        }
    }

    private void beginNextPrompt(GameData gameData, PermanentChoiceContext context, UUID opponentId) {
        switch (context) {
            case PermanentChoiceContext.ChooseOpponentForSubtype ctx ->
                    playerInputService.beginSubtypeChoice(gameData, opponentId, ctx.permanentId(),
                            ctx.allowedSubtypes(), ctx.landPlay());
            case PermanentChoiceContext.MemoriesReturningOpponentChoice ctx ->
                    memoriesReturningHandler.completeOpponentChoice(gameData, opponentId, ctx);
            case PermanentChoiceContext.MausoleumTurnkeyOpponentChoice ctx ->
                    mausoleumTurnkeyHandler.completeOpponentChoice(gameData, opponentId, ctx);
            case PermanentChoiceContext.BendOrBreakOpponentChoice ignored ->
                    bendOrBreakHandler.completeOpponentChoice(gameData, opponentId);
            case PermanentChoiceContext.CuratorOpponentChoice ignored -> beginPileSeparation(gameData, opponentId);
            default -> throw new IllegalStateException("Not an opponent choice: " + context);
        }
    }

    /** A Curator's chosen opponent: the revealed cards are separated into piles by whoever the disposition names. */
    private void beginPileSeparation(GameData gameData, UUID opponentId) {
        PendingPileSeparation state = gameData.pollPendingInteraction(PendingPileSeparation.class);
        gameData.queueInteraction(new PendingPileSeparation(state.controllerId(), opponentId,
                state.cards(), state.cardOwners(), state.pile1Ids(), state.pile2Ids(),
                state.disposition(), state.controllerChoosesPile()));
        if (state.disposition() == CardPileDisposition.HAND_WITH_FACE_DOWN_PILE) {
            playerInputService.beginMultiGraveyardChoice(gameData, state.controllerId(), state.cards(),
                    state.cards().size(),
                    "Look at the cards and select cards for the face-up pile (unselected cards form the face-down pile).");
            return;
        }
        UUID separatorId = state.controllerChoosesPile() ? opponentId : state.controllerId();
        playerInputService.beginMultiGraveyardChoice(gameData, separatorId, state.cards(), state.cards().size(),
                "Separate the revealed cards into two piles. Select cards for Pile 1 (unselected form Pile 2).");
    }
}
