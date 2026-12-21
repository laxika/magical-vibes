package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * The controller of a permanent being destroyed picks which of its destruction replacements, such as regeneration
 * shields, saves it (CR 614.8, 616.1); the answer is recorded on its departure batch.
 */
@Component
@RequiredArgsConstructor
public class RegenerationShieldContinuation implements ListChoiceContinuation<ChoiceContext.RegenerationShieldChoice> {

    private final DepartureService departureService;

    @Override
    public Set<Class<? extends ChoiceContext.RegenerationShieldChoice>> contextTypes() {
        return Set.of(ChoiceContext.RegenerationShieldChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext.RegenerationShieldChoice choice,
                         ListAnswer answer) {
        if (!choice.shields().containsKey(answer.key())) {
            throw new IllegalArgumentException("Invalid regeneration shield");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.RegenerationShieldChoice choice,
                          ListAnswer answer) {
        departureService.recordDestructionAnswer(gameData, choice.permanentId(), choice.shields().get(answer.key()));
        return Epilogue.DEATH_REPLAY_OR_SBA;
    }
}
