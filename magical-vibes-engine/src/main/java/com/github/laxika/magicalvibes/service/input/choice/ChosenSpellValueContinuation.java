package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaValueParity;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.function.Consumer;

/**
 * A player chooses a value a resolving spell or ability reads once it resumes ("choose a creature type", "choose a
 * color", "choose a number", "choose odd or even"): a creature, land, nonbasic land or planeswalker type, a card type,
 * a color, a number or a mana value parity. The value is recorded on the game's {@code chosenSpell…} field the
 * resumed resolution reads, and logged.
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
                ChoiceContext.SpellNumberChoice.class, ChoiceContext.SpellManaValueParityChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        chosenValue(context, answer.key());
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        ChosenValue chosen = chosenValue(context, answer.key());
        chosen.setter().accept(gameData);
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " chooses " + chosen.label() + "."));
        log.info("Game {} - {} chooses {} for a resolving spell or ability", gameData.id, player.getUsername(),
                chosen.label());
        return Epilogue.MAY_THEN_AUTO_PASS;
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
                yield new ChosenValue(gd -> gd.chosenSpellCardType = cardType,
                        cardType.getDisplayName().toLowerCase());
            }
            case ChoiceContext.SpellColorChoice ignored -> {
                CardColor color = CardColor.valueOf(key);
                yield new ChosenValue(gd -> gd.chosenSpellColor = color, color.name().toLowerCase());
            }
            case ChoiceContext.SpellNumberChoice ignored -> {
                int number = Integer.parseInt(key);
                yield new ChosenValue(gd -> gd.chosenSpellNumber = number, String.valueOf(number));
            }
            case ChoiceContext.SpellManaValueParityChoice ignored -> {
                ManaValueParity parity = ManaValueParity.valueOf(key);
                yield new ChosenValue(gd -> gd.chosenSpellManaValueParity = parity, key.toLowerCase());
            }
            default -> throw new IllegalStateException("Not a spell value choice: " + context);
        };
    }

    private static ChosenValue subtype(String key) {
        CardSubtype subtype = CardSubtype.valueOf(key);
        return new ChosenValue(gd -> gd.chosenSpellSubtype = subtype, subtype.getDisplayName());
    }

    /** How a chosen value is recorded on the game, and how the log names it. */
    private record ChosenValue(Consumer<GameData> setter, String label) {
    }
}
