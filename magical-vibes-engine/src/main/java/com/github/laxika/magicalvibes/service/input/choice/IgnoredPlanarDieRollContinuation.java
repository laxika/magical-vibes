package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.planar.PlanarDieResult;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** A player who rolled the planar die more than once for one roll ignores results until one is left. */
@Component
@RequiredArgsConstructor
public class IgnoredPlanarDieRollContinuation
        implements ListChoiceContinuation<ChoiceContext.IgnoredPlanarDieRollChoice> {

    private final PlanechaseService planechaseService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Set<Class<? extends ChoiceContext.IgnoredPlanarDieRollChoice>> contextTypes() {
        return Set.of(ChoiceContext.IgnoredPlanarDieRollChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.IgnoredPlanarDieRollChoice context,
                          ListAnswer answer) {
        List<PlanarDieResult> kept = new ArrayList<>(context.rolls());
        kept.remove(answer.index());
        if (context.ignoredRollsRemaining() > 1) {
            interactionHandlerRegistry.begin(gameData, new ChoiceContext.IgnoredPlanarDieRollChoice(
                    kept, context.ignoredRollsRemaining() - 1).askedOf(player.getId()));
            return Epilogue.NEXT_PROMPT;
        }
        planechaseService.completeRoll(gameData, player.getId(), kept.getFirst());
        return Epilogue.FINISH;
    }
}
