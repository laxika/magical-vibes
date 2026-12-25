package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardOrderContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.YesNoContext;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Shared logic for Lim-Dûl's Vault's "look at the top five cards" loop. Used by both the effect
 * handler (the first look) and the repeat/order interaction handlers (each accepted repeat).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LimDulsVaultSupport {

    /** "Look at the top five cards of your library." */
    public static final int LOOK_COUNT = 5;

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameQueryService gameQueryService;

    /**
     * Takes the top five cards (or the whole library, if smaller) off {@code controllerId}'s
     * library and begins the repeat prompt over them. An empty library still gets the prompt: the
     * player looks at no cards, may still pay life, and the process ends with the shuffle. Life can be paid only from
     * a life total of at least 1 (CR 119.4) that can change (CR 119.8).
     */
    public void beginLook(GameData gameData, UUID controllerId) {
        List<Card> library = gameData.playerDecks.get(controllerId);
        List<Card> lookedAt = new ArrayList<>();
        int count = library == null ? 0 : Math.min(LOOK_COUNT, library.size());
        for (int i = 0; i < count; i++) {
            lookedAt.add(library.removeFirst());
        }

        gameLogService.append(gameData, GameLog.text(
                gameData.playerIdToName.get(controllerId) + " looks at the top " + count
                        + " cards of their library (Lim-Dûl's Vault)."));
        log.info("Game {} - {} looks at {} cards for Lim-Dûl's Vault", gameData.id,
                gameData.playerIdToName.get(controllerId), count);

        // A yes/no prompt shows no cards, so its text, which only the deciding player is sent, names them.
        String names = lookedAt.stream().map(Card::getName).collect(Collectors.joining(", "));
        boolean canPayLife = gameData.getLife(controllerId) >= 1
                && gameQueryService.canPlayerLoseLife(gameData, controllerId);
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.YesNoPick(controllerId, GameText.plain(
                "Top of your library: " + names + ". Pay 1 life to put them on the bottom and look at five more?"),
                canPayLife, new YesNoContext.PayLifeToLookAtMore(lookedAt)));
    }

    /** Begins the "in any order" prompt for the held-out cards. */
    public void beginOrder(GameData gameData, UUID controllerId, List<Card> cards, boolean toBottom) {
        interactionHandlerRegistry.begin(gameData,
                PendingInteraction.LibraryReorder.forContext(controllerId, cards, toBottom,
                        toBottom
                                ? "Put these cards on the bottom of your library in any order"
                                : "Put these cards on top of your library in any order",
                        new CardOrderContext.LookedAtLibraryCards(toBottom)));
    }
}
