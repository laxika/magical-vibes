package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CombatDamageAssignmentMode;
import com.github.laxika.magicalvibes.service.combat.CombatDamageService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * A choice the combat damage step stops for before it deals damage: how a creature with competing damage assignment
 * effects assigns its combat damage, or which recipient the next point of a shared prevention effect shields. Once
 * nothing more is asked the step deals its damage and goes on, ending the answer itself.
 */
@Component
@RequiredArgsConstructor
public class CombatDamageChoiceContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final CombatDamageService combatDamageService;
    private final TurnProgressionService turnProgressionService;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.CombatDamageAssignmentModeChoice.class,
                ChoiceContext.CombatSharedDamagePreventionChoice.class);
    }

    /** A shared prevention point must go to one of the recipients still dealt more damage than it shields. */
    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        if (context instanceof ChoiceContext.CombatSharedDamagePreventionChoice choice) {
            combatDamageService.checkSharedCombatPreventionChoice(gameData, choice, answer.key());
        }
    }

    /** Ends with nothing: the resumed damage step ends the answer, or the next prevention point is asked. */
    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        switch (context) {
            case ChoiceContext.CombatDamageAssignmentModeChoice choice -> {
                gameData.combatRecords.assignmentModeChoices.put(choice.creatureId(),
                        ChoiceContext.CombatDamageAssignmentModeChoice.TOUGHNESS.equals(answer.key())
                                ? CombatDamageAssignmentMode.TOUGHNESS
                                : CombatDamageAssignmentMode.MANA_VALUE);
                dealCombatDamage(gameData);
            }
            case ChoiceContext.CombatSharedDamagePreventionChoice choice -> {
                if (combatDamageService.completeSharedCombatPreventionChoice(gameData, choice, answer.key())) {
                    dealCombatDamage(gameData);
                }
            }
            default -> throw new IllegalStateException("Not a combat damage choice: " + context);
        }
        return Epilogue.NONE;
    }

    private void dealCombatDamage(GameData gameData) {
        turnProgressionService.handleCombatResult(combatDamageService.resolveCombatDamage(gameData), gameData);
    }
}
