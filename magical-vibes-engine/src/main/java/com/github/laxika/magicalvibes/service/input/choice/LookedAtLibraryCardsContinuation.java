package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardOrderContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LimDulsVaultSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Cards looked at go back in the chosen order: on the bottom of the library, and then as many more are looked at, or,
 * the last time, on top after the library is shuffled.
 */
@Component
@RequiredArgsConstructor
public class LookedAtLibraryCardsContinuation
        implements CardOrderContinuation<CardOrderContext.LookedAtLibraryCards> {

    private final GameLogService gameLogService;
    private final LimDulsVaultSupport limDulsVaultSupport;

    @Override
    public Set<Class<? extends CardOrderContext.LookedAtLibraryCards>> contextTypes() {
        return Set.of(CardOrderContext.LookedAtLibraryCards.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardOrderContext.LookedAtLibraryCards context,
                          List<Card> ordered) {
        boolean lookAgain = context.lookAgain();
        // The shuffle happens before the last cards looked at go back, so they stay on top.
        if (!lookAgain) {
            LibraryShuffleHelper.shuffleLibrary(gameData, player.getId());
            gameLogService.append(gameData, GameLog.text(player.getUsername() + " shuffles their library."));
        }
        List<Card> library = gameData.playerDecks.get(player.getId());
        library.addAll(lookAgain ? library.size() : 0, ordered);
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " puts " + ordered.size()
                + " cards on the " + (lookAgain ? "bottom" : "top") + " of their library (Lim-Dûl's Vault)."));
        if (!lookAgain) {
            return Epilogue.FINISH;
        }
        limDulsVaultSupport.beginLook(gameData, player.getId());
        return Epilogue.NEXT_PROMPT;
    }
}
