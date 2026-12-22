package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.battlefield.PreEntryChoiceSupport;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Permanents chosen as another permanent is about to enter, for what it enters with: the matching permanents whose
 * counters are removed for counters of its own, or the permanents returned to pay an "as this enters, you may return"
 * (none to decline, or exactly as many as the cost returns, each still returnable). The paused entry resumes and ends
 * itself ({@link Epilogue#NONE}).
 */
@Component
public class PreEntryMultiChoiceContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final ObjectProvider<PreEntryChoiceSupport> preEntryChoiceSupport;

    /** The entry support is looked up when an answer comes, as it takes part in the answer cycle. */
    public PreEntryMultiChoiceContinuation(ObjectProvider<PreEntryChoiceSupport> preEntryChoiceSupport) {
        this.preEntryChoiceSupport = preEntryChoiceSupport;
    }

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.RemoveAllCountersAsEntersForCounters.class,
                MultiPermanentChoiceContext.AsEntersPayment.class);
    }

    @Override
    public void validate(GameData gameData, Player player, MultiPermanentChoiceContext context,
                         List<UUID> permanentIds) {
        if (context instanceof MultiPermanentChoiceContext.AsEntersPayment payment
                && !preEntryChoiceSupport.getObject().isValidAsEntersPayment(gameData, permanentIds, payment)) {
            throw new IllegalStateException("Choose none, or as many permanents as the cost returns that can still "
                    + "be returned");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        switch (context) {
            case MultiPermanentChoiceContext.RemoveAllCountersAsEntersForCounters ctx ->
                    preEntryChoiceSupport.getObject().completeCounterRemoval(gameData, permanentIds, ctx);
            case MultiPermanentChoiceContext.AsEntersPayment ctx ->
                    preEntryChoiceSupport.getObject().completeAsEntersPayment(gameData, permanentIds, ctx);
            default -> throw new IllegalStateException("Not a pre-entry multi-permanent choice: " + context);
        }
        return Epilogue.NONE;
    }
}
