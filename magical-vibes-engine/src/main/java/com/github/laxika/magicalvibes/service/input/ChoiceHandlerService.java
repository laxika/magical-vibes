package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.input.choice.ChoiceContinuationRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Takes a player's answer to a list choice ({@link PendingInteraction.ColorChoice}), which its context's choice
 * continuation carries out through {@link ChoiceContinuationRegistry}.
 */
@Service
@RequiredArgsConstructor
public class ChoiceHandlerService {

    private final ChoiceContinuationRegistry choiceContinuationRegistry;

    /**
     * Whether {@code context} asks the player to choose (name) a card name, so a static "the name
     * ... can't be chosen" ability (Glimpse, the Unthinkable) restricts the answer and its offered
     * suggestions. Liar's Pendulum's later yes/no guess shares the context but is not a name choice.
     */
    public static boolean isCardNameChoice(ChoiceContext context) {
        return context != null && context.acceptsUnlistedKey();
    }

    /**
     * Completes {@code key} as {@code player}'s answer to the awaited list choice: the registry checks it, clears the
     * prompt and runs the continuation of the choice's context.
     *
     * @throws IllegalStateException when no list choice is awaited, or the answer is refused
     */
    public void handleListChoice(GameData gameData, Player player, String key) {
        PendingInteraction.ColorChoice colorChoice =
                gameData.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        if (colorChoice == null) {
            throw new IllegalStateException("Not awaiting color choice");
        }
        choiceContinuationRegistry.completeList(gameData, player, colorChoice, key);
    }

    /**
     * The gain through which the resolving ability that asked for {@code permanent}'s choice came to it
     * ({@code StackEntry.getGainLink()}), so the choice is kept for the abilities gained with it (CR 607.5); {@code null}
     * for its own abilities and for a choice no ability of it is resolving to make ("as this enters").
     */
    public static String resolvingGainLink(GameData gameData, Permanent permanent) {
        StackEntry resolving = gameData.pendingEffectResolutionEntry;
        return resolving != null && permanent.getId().equals(resolving.getSourcePermanentId())
                ? resolving.getGainLink() : null;
    }
}
