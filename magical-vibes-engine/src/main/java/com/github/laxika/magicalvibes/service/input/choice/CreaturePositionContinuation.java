package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.battlefield.CreaturePositioningSupport;
import com.github.laxika.magicalvibes.service.input.LibraryChoiceHandlerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * The controller of a creature with positioning picks where in their line of creatures it stands: an entering
 * creature, whose held entry then goes on and ends the answer, or one whose controller changed.
 */
@Component
@RequiredArgsConstructor
public class CreaturePositionContinuation implements ListChoiceContinuation<ChoiceContext.CreaturePositionChoice> {

    private final CreaturePositioningSupport creaturePositioningSupport;
    private final LibraryChoiceHandlerService libraryChoiceHandlerService;

    @Override
    public Set<Class<? extends ChoiceContext.CreaturePositionChoice>> contextTypes() {
        return Set.of(ChoiceContext.CreaturePositionChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext.CreaturePositionChoice choice,
                         ListAnswer answer) {
        creaturePositioningSupport.validateChoice(gameData, choice, answer.key());
    }

    /**
     * Ends with nothing when the held entry went on (it ends the answer) or the next position was asked, else keeps
     * the priority passes.
     */
    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.CreaturePositionChoice choice,
                          ListAnswer answer) {
        BattlefieldEntryRequest request = creaturePositioningSupport.completeChoice(gameData, choice, answer.key());
        if (request != null) {
            libraryChoiceHandlerService.completeTappedEntryStateChoice(gameData, request);
            return Epilogue.NONE;
        }
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES;
    }
}
