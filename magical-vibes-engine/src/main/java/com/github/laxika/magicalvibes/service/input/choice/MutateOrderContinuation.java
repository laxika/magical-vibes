package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.battlefield.MutationSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * A resolving mutating creature spell's controller puts it on top of or under the creature it mutates onto
 * (CR 702.140c); the creature must still be there to merge with when the answer arrives.
 */
@Component
@RequiredArgsConstructor
public class MutateOrderContinuation implements ListChoiceContinuation<ChoiceContext.MutateOrderChoice> {

    private final MutationSupport mutationSupport;

    @Override
    public Set<Class<? extends ChoiceContext.MutateOrderChoice>> contextTypes() {
        return Set.of(ChoiceContext.MutateOrderChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext.MutateOrderChoice choice,
                         ListAnswer answer) {
        if (!mutationSupport.canMerge(gameData, choice.entry())) {
            throw new IllegalStateException("The creature being mutated is no longer on the battlefield");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.MutateOrderChoice choice,
                          ListAnswer answer) {
        mutationSupport.merge(gameData, choice.entry(), "TOP".equals(answer.key()));
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }
}
