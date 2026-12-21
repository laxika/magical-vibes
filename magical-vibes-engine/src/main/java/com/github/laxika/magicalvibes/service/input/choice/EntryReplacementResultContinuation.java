package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.input.LibraryChoiceHandlerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * The controller of an entering permanent picks the result of conflicting entry replacements (CR 616.1): whether it
 * enters tapped or untapped, or which of several "enters as a copy of" effects applies last and so makes the copy.
 * The answer is recorded on the held entry, which then goes on; that entry ends the answer itself.
 */
@Component
@RequiredArgsConstructor
public class EntryReplacementResultContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final LibraryChoiceHandlerService libraryChoiceHandlerService;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.TappedEntryStateChoice.class, ChoiceContext.EnterAsCopyOrderChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        BattlefieldEntryRequest request = switch (context) {
            case ChoiceContext.TappedEntryStateChoice choice -> {
                choice.request().permanent().setChosenTappedEntryState("Tapped".equals(answer.key()));
                yield choice.request();
            }
            case ChoiceContext.EnterAsCopyOrderChoice choice -> {
                choice.request().permanent().setChosenEnterAsCopySourceId(choice.sourceIds().get(answer.index()));
                yield choice.request();
            }
            default -> throw new IllegalStateException("Not an entry replacement result: " + context);
        };
        libraryChoiceHandlerService.completeTappedEntryStateChoice(gameData, request);
        return Epilogue.NONE;
    }
}
