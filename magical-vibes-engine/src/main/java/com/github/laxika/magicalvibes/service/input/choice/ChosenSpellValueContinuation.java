package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaValueParity;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * A player chooses a value a resolving spell or ability reads once it resumes ("choose a creature type", "choose a
 * color", "choose a number", "choose odd or even"): a creature, land, nonbasic land or planeswalker type, a card type,
 * a color, a number, a die result or a mana value parity. The value is kept on the entry the resolution is parked with
 * ({@link GameData#pendingEffectResolutionEntry}), where its next steps read it, and logged.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChosenSpellValueContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final GameLogService gameLogService;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.SpellCreatureTypeChoice.class, ChoiceContext.SpellNonbasicLandTypeChoice.class,
                ChoiceContext.SpellLandTypeChoice.class, ChoiceContext.SpellPlaneswalkerTypeChoice.class,
                ChoiceContext.SpellCardTypeChoice.class, ChoiceContext.SpellColorChoice.class,
                ChoiceContext.SpellNumberChoice.class, ChoiceContext.DieResultChoice.class,
                ChoiceContext.SpellManaValueParityChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        chosenValue(context, answer.key());
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        ChosenValue chosen = chosenValue(context, answer.key());
        StackEntry resolving = gameData.pendingEffectResolutionEntry;
        if (resolving == null) {
            throw new IllegalStateException("No resolution waits for this choice: " + context);
        }
        chosen.keeper().keep(resolving, player.getId());
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " chooses " + chosen.label() + "."));
        log.info("Game {} - {} chooses {} for a resolving spell or ability", gameData.id, player.getUsername(),
                chosen.label());
        return Epilogue.FINISH;
    }

    /** Parses {@code key} for {@code context}: how it is recorded and how the log names it. */
    private static ChosenValue chosenValue(ChoiceContext context, String key) {
        return switch (context) {
            case ChoiceContext.SpellCreatureTypeChoice ignored -> subtype(key);
            case ChoiceContext.SpellNonbasicLandTypeChoice ignored -> subtype(key);
            case ChoiceContext.SpellLandTypeChoice ignored -> subtype(key);
            case ChoiceContext.SpellPlaneswalkerTypeChoice ignored -> subtype(key);
            case ChoiceContext.SpellCardTypeChoice ignored -> {
                CardType cardType = CardType.valueOf(key);
                yield new ChosenValue((entry, chooser) -> entry.setChosenCardType(cardType),
                        cardType.getDisplayName().toLowerCase());
            }
            case ChoiceContext.SpellColorChoice ignored -> {
                CardColor color = CardColor.valueOf(key);
                yield new ChosenValue((entry, chooser) -> entry.getChosenColors().put(chooser, color),
                        color.name().toLowerCase());
            }
            case ChoiceContext.SpellNumberChoice ignored -> {
                int number = Integer.parseInt(key);
                yield new ChosenValue((entry, chooser) -> entry.setXValue(number), String.valueOf(number));
            }
            case ChoiceContext.DieResultChoice dice -> {
                int chosen = Integer.parseInt(key);
                yield new ChosenValue((entry, chooser) -> {
                    entry.setXValue(chosen);
                    entry.setEventValue(chosen == dice.firstResult() ? dice.secondResult() : dice.firstResult());
                }, String.valueOf(chosen));
            }
            case ChoiceContext.SpellManaValueParityChoice ignored -> {
                ManaValueParity parity = ManaValueParity.valueOf(key);
                yield new ChosenValue((entry, chooser) -> entry.setChosenParity(parity), key.toLowerCase());
            }
            default -> throw new IllegalStateException("Not a spell value choice: " + context);
        };
    }

    private static ChosenValue subtype(String key) {
        CardSubtype subtype = CardSubtype.valueOf(key);
        return new ChosenValue((entry, chooser) -> entry.getChosenSubtypes().put(chooser, subtype),
                subtype.getDisplayName());
    }

    /** How a chosen value is kept on the resolving entry, and how the log names it. */
    private record ChosenValue(Keeper keeper, String label) {
    }

    /** Keeps the value its chooser chose on the resolving entry. */
    @FunctionalInterface
    private interface Keeper {

        void keep(StackEntry resolving, UUID chooserId);
    }
}
