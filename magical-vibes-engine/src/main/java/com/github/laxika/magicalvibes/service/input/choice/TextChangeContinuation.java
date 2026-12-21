package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TextReplacement;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.TextChangeEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.TextChangeTransformer;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * A text-changing effect (Mind Bend, Glamerdye, Artificial Evolution) asks for two words in turn: the color word,
 * basic land type or creature type to replace, then its replacement of the same kind. The second answer changes the
 * text of the target permanent, or of the target spell and the permanent it becomes. A card with a fixed replacement
 * creature type asks only the first.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TextChangeContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.TextChangeFromWord.class, ChoiceContext.TextChangeToWord.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        String chosenWord = answer.key();
        switch (context) {
            case ChoiceContext.TextChangeFromWord from -> {
                boolean isCreatureType = GameQueryService.TEXT_CHANGE_CREATURE_TYPES.contains(chosenWord);
                if (!GameQueryService.TEXT_CHANGE_COLOR_WORDS.contains(chosenWord)
                        && !GameQueryService.TEXT_CHANGE_LAND_TYPES.contains(chosenWord) && !isCreatureType) {
                    throw new IllegalArgumentException("Invalid choice: " + chosenWord);
                }
                if (from.fixedReplacementCreatureType() != null && isCreatureType) {
                    String fixedWord = from.fixedReplacementCreatureType().name();
                    if (!answer.choice().keys().contains(fixedWord)) {
                        throw new IllegalArgumentException("Invalid choice: " + fixedWord);
                    }
                    validateReplacementWord(fixedReplacement(from, chosenWord), fixedWord);
                }
            }
            case ChoiceContext.TextChangeToWord to -> validateReplacementWord(to, chosenWord);
            default -> throw new IllegalStateException("Not a text change choice: " + context);
        }
    }

    private static void validateReplacementWord(ChoiceContext.TextChangeToWord ctx, String chosenWord) {
        if (ctx.isColor()) {
            if (!GameQueryService.TEXT_CHANGE_COLOR_WORDS.contains(chosenWord)) {
                throw new IllegalArgumentException("Invalid color choice: " + chosenWord);
            }
        } else if (ctx.isCreatureType()) {
            if (!GameQueryService.TEXT_CHANGE_CREATURE_TYPES.contains(chosenWord)
                    || ctx.excludedReplacementCreatureType() != null
                    && chosenWord.equals(ctx.excludedReplacementCreatureType().name())) {
                throw new IllegalArgumentException("Invalid creature type choice: " + chosenWord);
            }
        } else if (!GameQueryService.TEXT_CHANGE_LAND_TYPES.contains(chosenWord)) {
            throw new IllegalArgumentException("Invalid land type choice: " + chosenWord);
        }
    }

    /** The second step of {@code from} when its replacement creature type is fixed by the card. */
    private static ChoiceContext.TextChangeToWord fixedReplacement(ChoiceContext.TextChangeFromWord from,
                                                                   String chosenWord) {
        return new ChoiceContext.TextChangeToWord(from.targetId(), chosenWord, false, from.untilEndOfTurn(),
                true, from.excludedReplacementCreatureType(), from.sourceCardName(), from.sourcePermanentId());
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        return switch (context) {
            case ChoiceContext.TextChangeFromWord from -> askReplacementWord(gameData, player, answer.key(), from);
            case ChoiceContext.TextChangeToWord to -> changeText(gameData, player, answer.key(), to);
            default -> throw new IllegalStateException("Not a text change choice: " + context);
        };
    }

    private Epilogue askReplacementWord(GameData gameData, Player player, String chosenWord,
                                        ChoiceContext.TextChangeFromWord ctx) {
        boolean isColor = GameQueryService.TEXT_CHANGE_COLOR_WORDS.contains(chosenWord);
        boolean isLandType = GameQueryService.TEXT_CHANGE_LAND_TYPES.contains(chosenWord);
        boolean isCreatureType = GameQueryService.TEXT_CHANGE_CREATURE_TYPES.contains(chosenWord);
        if (ctx.fixedReplacementCreatureType() != null && isCreatureType) {
            return changeText(gameData, player, ctx.fixedReplacementCreatureType().name(),
                    fixedReplacement(ctx, chosenWord));
        }

        ChoiceContext.TextChangeToWord choiceContext =
                new ChoiceContext.TextChangeToWord(ctx.targetId(), chosenWord, isColor, ctx.untilEndOfTurn(),
                        isCreatureType, ctx.excludedReplacementCreatureType(), ctx.sourceCardName(),
                        ctx.sourcePermanentId());

        List<String> remainingOptions;
        String promptType;
        if (isColor) {
            remainingOptions = GameQueryService.TEXT_CHANGE_COLOR_WORDS.stream()
                    .filter(c -> !c.equals(chosenWord)).toList();
            promptType = "color word";
        } else if (isLandType) {
            remainingOptions = GameQueryService.TEXT_CHANGE_LAND_TYPES.stream()
                    .filter(t -> !t.equals(chosenWord)).toList();
            promptType = "basic land type";
        } else {
            remainingOptions = GameQueryService.TEXT_CHANGE_CREATURE_TYPES.stream()
                    .filter(t -> !t.equals(chosenWord) && (ctx.excludedReplacementCreatureType() == null
                            || !t.equals(ctx.excludedReplacementCreatureType().name())))
                    .toList();
            promptType = "creature type";
        }

        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                player.getId(), null, null, choiceContext, remainingOptions,
                "Choose the replacement " + promptType + "."));
        log.info("Game {} - Awaiting {} to choose replacement word for text change", gameData.id,
                player.getUsername());
        return Epilogue.NONE;
    }

    private Epilogue changeText(GameData gameData, Player player, String chosenWord,
                                ChoiceContext.TextChangeToWord ctx) {
        String fromText = textChangeChoiceToWord(ctx.fromWord());
        String toText = textChangeChoiceToWord(chosenWord);

        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
        if (target != null) {
            // A layer-3 effect (CR 613.1c) for the duration the card states; none means for the rest of the game
            // (CR 611.2a), which on a permanent ends as it leaves the battlefield (CR 400.7).
            gameData.addEffectOnPermanent(ctx.sourceCardName(), ctx.sourcePermanentId(), player.getId(),
                    new TextChangeEffect(fromText, toText), target.getId(),
                    ctx.untilEndOfTurn() ? Duration.UNTIL_END_OF_TURN : Duration.PERMANENT);

            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " changes all instances of "
                    + fromText + " to " + toText + " on ", target.getCard(), "."));
            log.info("Game {} - {} changes {} to {} on {}", gameData.id, player.getUsername(), fromText, toText,
                    target.getCard().getName());
        } else {
            // A text change affects the spell's resolving effects and carries onto a permanent that spell becomes.
            // It is recorded by the spell's card: a face-down spell's target id is its own stack id, and effects
            // applied to it still apply once its permanent is turned face up (CR 708.8).
            StackEntry targetSpell = gameQueryService.findStackEntryByCardId(gameData, ctx.targetId());
            if (targetSpell != null) {
                TextReplacement replacement = new TextReplacement(fromText, toText, ctx.untilEndOfTurn(),
                        gameData.nextTimestamp());
                gameData.spellTextReplacements
                        .computeIfAbsent(targetSpell.getCard().getId(), k -> new ArrayList<>())
                        .add(replacement);
                List<CardEffect> effects = targetSpell.getEffectsToResolve();
                for (int i = 0; i < effects.size(); i++) {
                    targetSpell.replaceEffectToResolve(i,
                            TextChangeTransformer.transform(effects.get(i), List.of(replacement)));
                }
                gameLogService.append(gameData, GameLog.textCardText(player.getUsername()
                        + " changes all instances of " + fromText + " to " + toText + " on ", targetSpell.getCard(),
                        "."));
                log.info("Game {} - {} changes {} to {} on spell {}", gameData.id, player.getUsername(), fromText,
                        toText, targetSpell.getCard().getName());
            }
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private static String textChangeChoiceToWord(String choice) {
        return switch (choice) {
            case "WHITE" -> "white";
            case "BLUE" -> "blue";
            case "BLACK" -> "black";
            case "RED" -> "red";
            case "GREEN" -> "green";
            case "PLAINS" -> "Plains";
            case "ISLAND" -> "Island";
            case "SWAMP" -> "Swamp";
            case "MOUNTAIN" -> "Mountain";
            case "FOREST" -> "Forest";
            default -> CardSubtype.valueOf(choice).getDisplayName();
        };
    }
}
