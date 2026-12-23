package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import java.util.Objects;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfAndReturnTransformedEffect;
import com.github.laxika.magicalvibes.service.battlefield.ExileAndReturnTransformedService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link ExileSelfAndReturnTransformedEffect}: exiles the source and returns it transformed, and records the
 * RETURN step (the permanent it became, its owner) so "If you do, …" after it reads whether it came back. It
 * never prompts.
 */
@Component
@RequiredArgsConstructor
public class ExileSelfAndReturnTransformedEffectHandler implements NormalEffectHandlerBean {

    private final ExileAndReturnTransformedService exileAndReturnTransformedService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileSelfAndReturnTransformedEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        entry.recordStep(StepKind.RETURN, StepOutcome.NONE);
        if (entry.getSourcePermanentId() == null) {
            return;
        }
        Permanent source = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        List<UUID> cardIds = source == null ? List.of()
                : source.cardsLeavingBattlefield().stream().map(Card::getId).toList();
        boolean returned = exileAndReturnTransformedService.exileAndReturnTransformed(
                gameData, entry.getSourcePermanentId(),
                ((ExileSelfAndReturnTransformedEffect) effect).underControllerControl(), entry.getControllerId());
        List<Permanent> back = returned ? returnedPermanents(gameData, cardIds) : List.of();
        if (back.isEmpty()) {
            return;
        }
        entry.recordStep(StepKind.RETURN, StepOutcome.ofObjects(back.stream().map(Permanent::getId).toList(),
                back.stream().map(permanent -> permanent.getOriginalCard().getOwnerId())
                        .filter(Objects::nonNull).distinct().toList()));
    }

    /** The permanents the cards {@code cardIds} became as they returned, showing either face. */
    private static List<Permanent> returnedPermanents(GameData gameData, List<UUID> cardIds) {
        return gameData.playerBattlefields.values().stream().flatMap(List::stream)
                .filter(permanent -> cardIds.contains(permanent.getOriginalCard().getId()))
                .toList();
    }
}
