package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.HandToLibraryPlacement;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Cards chosen from the player's own hand go on their library, whose end that player may still have to choose. */
@Component
@RequiredArgsConstructor
public class PutOnLibraryContinuation implements CardChoiceContinuation<CardChoiceContext.PutOnLibrary> {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameLogService gameLogService;

    @Override
    public Set<Class<? extends CardChoiceContext.PutOnLibrary>> contextTypes() {
        return Set.of(CardChoiceContext.PutOnLibrary.class);
    }

    /** The question for {@code count} cards that go where {@code placement} says. */
    public static GameText prompt(int count, HandToLibraryPlacement placement) {
        return GameText.plain("Choose " + count + " card(s) to put on " + switch (placement) {
            case TOP -> "top of";
            case BOTTOM -> "the bottom of";
            case PLAYER_CHOICE -> "top or bottom of";
        } + " your library.");
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext.PutOnLibrary context,
                          List<Card> cards) {
        if (cards.isEmpty()) {
            return Epilogue.FINISH;
        }
        if (context.placement() == HandToLibraryPlacement.PLAYER_CHOICE) {
            interactionHandlerRegistry.begin(gameData, new ChoiceContext.HandCardsLibraryEndChoice(
                    cards.stream().map(Card::getId).toList()).askedOf(player.getId()));
            return Epilogue.NEXT_PROMPT;
        }
        boolean onTop = context.placement() == HandToLibraryPlacement.TOP;
        List<Card> moving = new ArrayList<>();
        // The cards move together, so a "one or more" trigger sees one event (CR 603.2c).
        gameData.rulesEvents.together(() -> {
            List<Card> hand = gameData.playerHands.get(player.getId());
            List<Card> library = gameData.playerDecks.get(player.getId());
            cards.stream().filter(hand::remove).forEach(moving::add);
            library.addAll(onTop ? 0 : library.size(), moving);
        });
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " puts " + moving.size()
                + " card(s) on " + (onTop ? "top" : "bottom") + " of their library."));
        return Epilogue.FINISH;
    }
}
