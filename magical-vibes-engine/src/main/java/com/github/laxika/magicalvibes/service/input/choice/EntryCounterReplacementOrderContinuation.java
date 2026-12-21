package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.input.LibraryChoiceHandlerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * The controller of an entering permanent orders the replacement effects that modify the counters it enters with
 * (CR 616.1). The held entry asks for the next one or goes on, and ends the answer itself.
 */
@Component
@RequiredArgsConstructor
public class EntryCounterReplacementOrderContinuation
        implements ListChoiceContinuation<ChoiceContext.EntryCounterReplacementOrder> {

    private final LibraryChoiceHandlerService libraryChoiceHandlerService;

    @Override
    public Set<Class<? extends ChoiceContext.EntryCounterReplacementOrder>> contextTypes() {
        return Set.of(ChoiceContext.EntryCounterReplacementOrder.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.EntryCounterReplacementOrder order,
                          ListAnswer answer) {
        libraryChoiceHandlerService.completeEntryCounterReplacementOrder(gameData, order, answer.key());
        return Epilogue.NONE;
    }
}
