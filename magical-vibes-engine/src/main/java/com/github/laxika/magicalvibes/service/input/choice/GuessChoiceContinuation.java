package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ToymakersTrapEffectHandler;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * A secret number or a guess: Master of Predicaments' guess at a chosen card's mana value (a wrong guess offers the
 * card to cast for free, a right one goes on with the resolution) and Toymaker's Trap's chosen number and the
 * opponent's guess at it (its handler goes on and ends the answer itself, {@link Epilogue#NONE}).
 */
@Component
@RequiredArgsConstructor
public class GuessChoiceContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final ToymakersTrapEffectHandler toymakersTrapEffectHandler;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.MasterOfPredicamentsGuessChoice.class, ChoiceContext.ToymakersTrapChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        return switch (context) {
            case ChoiceContext.MasterOfPredicamentsGuessChoice guess -> guessManaValue(gameData, player, guess,
                    ("Greater than " + guess.guessThreshold()).equals(answer.key()));
            case ChoiceContext.ToymakersTrapChoice trap -> {
                int chosenNumber = Integer.parseInt(answer.key());
                if (trap.guess()) {
                    toymakersTrapEffectHandler.completeGuess(gameData, trap, chosenNumber);
                } else {
                    toymakersTrapEffectHandler.completeNumberChoice(gameData, trap, chosenNumber);
                }
                yield Epilogue.NONE;
            }
            default -> throw new IllegalStateException("Not a guess: " + context);
        };
    }

    private Epilogue guessManaValue(GameData gameData, Player player,
                                    ChoiceContext.MasterOfPredicamentsGuessChoice ctx, boolean guessedGreater) {
        gameLogService.append(gameData, GameLog.text(
                player.getUsername() + " guesses whether the chosen card's mana value is greater than "
                        + ctx.guessThreshold() + "."));

        boolean actualGreater = gameData.manaValueOf(ctx.selectedCard()) > ctx.guessThreshold();
        if (actualGreater != guessedGreater && !ctx.selectedCard().hasType(CardType.LAND)) {
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                    ctx.selectedCard(),
                    ctx.controllerId(),
                    List.of(new MayCastFromHandWithoutPayingManaCostEffect(
                            false, null, ctx.incorrectGuessDeclineEffect())),
                    GameText.plain("Cast the chosen card without paying its mana cost?")));
            playerInputService.processNextMayAbility(gameData);
            return Epilogue.NONE;
        }

        queueGuessFollowUp(gameData, ctx.incorrectGuessDeclineEffect());
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private static void queueGuessFollowUp(GameData gameData, CardEffect followUp) {
        if (followUp == null || gameData.pendingEffectResolutionEntry == null) {
            return;
        }
        gameData.pendingEffectResolutionEntry.insertEffectsToResolve(
                gameData.pendingEffectResolutionIndex, List.of(followUp));
    }
}
