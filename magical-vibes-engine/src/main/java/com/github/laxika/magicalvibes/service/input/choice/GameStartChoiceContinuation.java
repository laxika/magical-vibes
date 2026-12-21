package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LegacyWordSupport;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * A conspiracy's owner makes its pregame choice as the game begins: a Legacy card's keyword or ability word, or a
 * Secret Mission's mission, chosen secretly (only that a mission was chosen is logged). The game then goes on
 * starting ({@link Epilogue#START_GAME}).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GameStartChoiceContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final GameLogService gameLogService;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.LegacyWordChoice.class, ChoiceContext.SecretMissionChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        switch (context) {
            case ChoiceContext.LegacyWordChoice choice -> {
                String normalizedWord = LegacyWordSupport.normalize(answer.key());
                boolean offered = choice.options().stream()
                        .anyMatch(option -> LegacyWordSupport.normalize(option).equals(normalizedWord));
                if (!offered) {
                    throw new IllegalArgumentException(
                            "Invalid Legacy keyword or ability word choice: " + answer.key());
                }
            }
            case ChoiceContext.SecretMissionChoice choice -> {
                if (!choice.missions().contains(answer.key())) {
                    throw new IllegalArgumentException("Invalid mission: " + answer.key());
                }
            }
            default -> throw new IllegalStateException("Not a pregame choice: " + context);
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        switch (context) {
            case ChoiceContext.LegacyWordChoice choice -> {
                String normalizedWord = LegacyWordSupport.normalize(answer.key());
                gameData.legacyChosenWordsByCardId.put(choice.sourceCard().getId(), normalizedWord);
                gameLogService.append(gameData, GameLog.textCardText(
                        player.getUsername() + " chooses " + normalizedWord + " for ", choice.sourceCard(), "."));
                log.info("Game {} - {} chooses {} for {}", gameData.id, player.getUsername(), normalizedWord,
                        choice.sourceCard().getName());
            }
            case ChoiceContext.SecretMissionChoice choice -> {
                gameData.secretMissionChoices.put(choice.sourceCard().getId(),
                        choice.missions().indexOf(answer.key()));
                gameLogService.append(gameData, GameLog.textCardText(
                        player.getUsername() + " secretly chooses a mission for ", choice.sourceCard(), "."));
                log.info("Game {} - {} secretly chooses a mission for {}", gameData.id, player.getUsername(),
                        choice.sourceCard().getName());
            }
            default -> throw new IllegalStateException("Not a pregame choice: " + context);
        }
        return Epilogue.START_GAME;
    }
}
