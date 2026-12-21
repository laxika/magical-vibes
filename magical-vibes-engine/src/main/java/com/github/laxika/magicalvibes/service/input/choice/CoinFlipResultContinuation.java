package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.entryfx.FlipCoinOnEnterEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.CoinFlipService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * A player who flipped more than one coin for one flip (Krark's Thumb) keeps one result and ignores the others: for a
 * flip recorded by {@link CoinFlipService}, or for a permanent's "flip a coin as it enters", whose entry then goes on.
 */
@Component
@RequiredArgsConstructor
public class CoinFlipResultContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final CoinFlipService coinFlipService;
    private final FlipCoinOnEnterEffectHandler flipCoinOnEnterEffectHandler;
    private final GameQueryService gameQueryService;
    private final BattlefieldEntryService battlefieldEntryService;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.CoinFlipResultChoice.class, ChoiceContext.EntryCoinFlipResultChoice.class);
    }

    /** A recorded flip's result can be chosen only while it still waits for one. */
    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        if (context instanceof ChoiceContext.CoinFlipResultChoice choice
                && !coinFlipService.canChooseResult(gameData, choice.coinIndex())) {
            throw new IllegalStateException("That coin flip's result was already chosen");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        boolean heads = ChoiceContext.CoinFlipResultChoice.HEADS.equals(answer.key());
        return switch (context) {
            case ChoiceContext.CoinFlipResultChoice choice -> keepRecordedResult(gameData, choice, heads);
            case ChoiceContext.EntryCoinFlipResultChoice choice -> keepEntryResult(gameData, choice, heads);
            default -> throw new IllegalStateException("Not a coin flip result choice: " + context);
        };
    }

    /**
     * Ends with nothing while the next flip's result is asked or once the stopped answer or effect is completed again
     * with every kept result; else the stopped effect is done and the answer ends as the default does.
     */
    private Epilogue keepRecordedResult(GameData gameData, ChoiceContext.CoinFlipResultChoice choice, boolean heads) {
        coinFlipService.chooseResult(gameData, choice.coinIndex(), heads);
        if (coinFlipService.beginNextResultChoice(gameData)) {
            return Epilogue.NONE;
        }
        // Every kept result is chosen: the stopped answer is completed again, or the stopped effect resolves
        // again, with them.
        if (coinFlipService.completeAgainAfterResultChoices(gameData)) {
            return Epilogue.NONE;
        }
        gameData.rerunCurrentEffectAfterInteraction = false;
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    /** Ends with nothing when the entry's abilities opened a prompt, else checks state-based actions. */
    private Epilogue keepEntryResult(GameData gameData, ChoiceContext.EntryCoinFlipResultChoice ctx, boolean heads) {
        Permanent perm = gameQueryService.findPermanentById(gameData, ctx.permanentId());
        if (perm != null) {
            flipCoinOnEnterEffectHandler.keepResult(gameData, ctx.controllerId(), perm, heads);
        }
        battlefieldEntryService.processCreatureETBEffects(gameData, ctx.controllerId(), ctx.card(), ctx.targetId(),
                ctx.wasCastFromHand(), ctx.etbMode(), ctx.xValue(), ctx.kicked(), ctx.targetIds(),
                ctx.repeatedAdditionalCosts(), ctx.convokeCreatureIds());
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }
}
