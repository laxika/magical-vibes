package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.RedistributePlayerLifeTotalsSupport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * A choice whose first change is to life totals, which may make a Lich's Duel Mastery be sacrificed: the new life
 * totals a redistribution picks ({@link Epilogue#MAY_THEN_AUTO_PASS}), and the life paid as a permanent enters (its
 * deferred entering abilities follow; {@link Epilogue#SBA_MAY_THEN_AUTO_PASS} once nothing more is asked). Such an
 * answer {@linkplain #killsBeforeChangingAnything kills before it changes anything}: the death replacements it would
 * meet are asked about first (CR 616.1) and the answer is applied again after.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LifeChoiceContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final RedistributePlayerLifeTotalsSupport redistributePlayerLifeTotalsSupport;
    private final GameQueryService gameQueryService;
    private final LifeSupport lifeSupport;
    private final GameLogService gameLogService;
    private final BattlefieldEntryService battlefieldEntryService;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.RedistributePlayerLifeTotalsChoice.class,
                ChoiceContext.PayAnyAmountOfLifeAsEnters.class);
    }

    /**
     * The new life totals always come first; a life payment (paying life is losing it, CR 119.4) only when some life
     * is paid.
     */
    @Override
    public boolean killsBeforeChangingAnything(ChoiceContext context, ListAnswer answer) {
        return context instanceof ChoiceContext.RedistributePlayerLifeTotalsChoice
                || Integer.parseInt(answer.key()) > 0;
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        return switch (context) {
            case ChoiceContext.RedistributePlayerLifeTotalsChoice redistribution -> {
                redistributePlayerLifeTotalsSupport.applyChoice(gameData, answer.key(), redistribution.choices());
                yield Epilogue.MAY_THEN_AUTO_PASS;
            }
            case ChoiceContext.PayAnyAmountOfLifeAsEnters asEnters ->
                    payAnyAmountOfLifeAsEnters(gameData, Integer.parseInt(answer.key()), asEnters);
            default -> throw new IllegalStateException("Not a life choice: " + context);
        };
    }

    /**
     * Pays the life chosen as the permanent enters ({@code ctx.controllerId()} chose it) and goes on with its entering.
     * Closes the death replacement window after the payment, since nothing after it may happen twice.
     */
    private Epilogue payAnyAmountOfLifeAsEnters(GameData gameData, int paid,
                                                ChoiceContext.PayAnyAmountOfLifeAsEnters ctx) {
        Permanent perm = gameQueryService.findPermanentById(gameData, ctx.permanentId());
        if (perm != null) {
            perm.setChosenNumber(paid);
        }

        if (paid > 0) {
            lifeSupport.applyLifePayment(gameData, ctx.controllerId(), paid, ctx.card().getName());
            gameData.deathReplacementsCanRerunEffect = false;
        }

        String playerName = gameData.playerIdToName.get(ctx.controllerId());
        gameLogService.append(gameData, GameLog.textCardText(
                playerName + " pays " + paid + " life for ", ctx.card(), "."));
        log.info("Game {} - {} pays {} life for {}", gameData.id, playerName, paid, ctx.card().getName());

        // The life payment deferred the permanent's ETB triggers (skipped while input was pending).
        battlefieldEntryService.processCreatureETBEffects(gameData, ctx.controllerId(), ctx.card(),
                ctx.targetId(), ctx.wasCastFromHand(), ctx.etbMode(), ctx.kicked());

        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }
}
