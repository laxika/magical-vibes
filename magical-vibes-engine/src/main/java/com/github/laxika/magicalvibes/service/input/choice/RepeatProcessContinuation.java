package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.YesNoContext;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.AdNauseamSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LimDulsVaultSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * "Repeat this process": "yes" does it once more, which asks again while it can go on, and "no" ends it. A life loss or
 * payment that starts the repeat may make a Lich's Duel Mastery be sacrificed, so the death replacements that meets are
 * asked about before anything changes (CR 616.1).
 */
@Component
@RequiredArgsConstructor
public class RepeatProcessContinuation implements YesNoChoiceContinuation<YesNoContext> {

    private final AdNauseamSupport adNauseamSupport;
    private final LimDulsVaultSupport limDulsVaultSupport;
    private final LifeSupport lifeSupport;
    private final GameLogService gameLogService;

    @Override
    public Set<Class<? extends YesNoContext>> contextTypes() {
        return Set.of(YesNoContext.RevealNextCardForLife.class, YesNoContext.PayLifeToLookAtMore.class);
    }

    @Override
    public boolean killsBeforeChangingAnything(YesNoContext context, Boolean accepted) {
        return accepted && (context instanceof YesNoContext.RevealNextCardForLife
                || context instanceof YesNoContext.PayLifeToLookAtMore);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, YesNoContext context, Boolean accepted) {
        boolean askedAgain = switch (context) {
            case YesNoContext.RevealNextCardForLife reveal ->
                    revealNextCard(gameData, player, reveal.sourceName(), accepted);
            case YesNoContext.PayLifeToLookAtMore look -> {
                payLifeToLookAtMore(gameData, player, look.lookedAt(), accepted);
                yield true;
            }
            default -> throw new IllegalStateException("Not a repeated process: " + context);
        };
        return askedAgain ? Epilogue.NEXT_PROMPT : Epilogue.FINISH;
    }

    private boolean revealNextCard(GameData gameData, Player player, String sourceName, boolean accepted) {
        if (!accepted) {
            gameLogService.append(gameData, GameLog.text(
                    player.getUsername() + " stops revealing cards (" + sourceName + ")."));
            return false;
        }
        adNauseamSupport.revealTopCardAndLoseLife(gameData, player.getId(), sourceName);
        return adNauseamSupport.beginRepeatPromptIfPossible(gameData, player.getId(), sourceName);
    }

    private void payLifeToLookAtMore(GameData gameData, Player player, List<Card> lookedAt, boolean accepted) {
        if (accepted) {
            lifeSupport.applyLifePayment(gameData, player.getId(), 1, "Lim-Dûl's Vault");
        } else {
            gameLogService.append(gameData, GameLog.text(player.getUsername() + " stops looking (Lim-Dûl's Vault)."));
        }
        limDulsVaultSupport.beginOrder(gameData, player.getId(), lookedAt, accepted);
    }
}
