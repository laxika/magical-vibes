package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPlayerChoosesOneEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Opens a modal choice for the player identified by the stack entry's target; the option chosen becomes the
 * resolution's next steps. A villainous choice is first taken apart into steps after itself: one for each player who
 * faces it and, as a player reaches theirs, one for each time they face it, so every choice is fully performed before
 * the next is made (CR 701.55c, 701.55d). The player facing it is the entry's facing player
 * ({@code Subjects.facingPlayer()}).
 */
@Component
@RequiredArgsConstructor
public class TargetPlayerChoosesOneEffectHandler implements NormalEffectHandlerBean {

    private final PlayerInputService playerInputService;
    private final GameQueryService gameQueryService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return TargetPlayerChoosesOneEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        TargetPlayerChoosesOneEffect choice = (TargetPlayerChoosesOneEffect) effect;
        if (choice.players() != null) {
            insertNext(entry, subjectResolutionService.players(gameData, entry, effect, choice.players()).stream()
                    .map(choice::facedBy)
                    .toList());
            return;
        }
        TargetPlayerChoosesOneEffect.Facing facing = choice.facing();
        UUID chooserId = facing != null ? facing.playerId()
                : entry.getTargetId() != null ? entry.getTargetId() : entry.getControllerId();
        if (!gameData.playerIds.contains(chooserId)) {
            return;
        }
        // The option chosen is performed after this step, which never runs again: a flag an earlier step's question left
        // set would ask the same choice forever.
        gameData.rerunCurrentEffectAfterInteraction = false;
        ChooseOneEffect options = new ChooseOneEffect(choice.options());
        if (!choice.villainousChoice()) {
            playerInputService.beginChooseModeChoice(gameData, chooserId, entry.getCard(), options);
        } else if (facing == null || facing.times() == 0) {
            int times = 1 + gameQueryService.countAdditionalVillainousChoices(gameData, chooserId);
            List<TargetPlayerChoosesOneEffect> steps = new ArrayList<>();
            for (int time = 1; time <= times; time++) {
                steps.add(choice.facedBy(chooserId, time, times));
            }
            insertNext(entry, steps);
        } else {
            // The entry's target stays what it was: an option may read it ("that creature").
            entry.setFacingPlayerId(chooserId);
            playerInputService.beginVillainousChoice(gameData, chooserId, entry.getCard(), options,
                    facing.time(), facing.times());
        }
    }

    private static void insertNext(StackEntry entry, List<TargetPlayerChoosesOneEffect> steps) {
        entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.copyOf(steps));
    }
}
