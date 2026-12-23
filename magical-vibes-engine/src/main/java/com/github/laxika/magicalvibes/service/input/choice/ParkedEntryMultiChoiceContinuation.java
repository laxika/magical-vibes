package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChoosePermanentsEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseTwoCreaturesByPowerDifferenceEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.CreateTokenCopiesOfChosenDistinctControlledTokensEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.PhaseOutUpToNControlledPermanentsEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ReturnChosenPermanentsToHandEffectHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * The permanents chosen for the effect parked in {@code pendingEffectResolutionEntry}, which goes on with them:
 * <ul>
 *   <li>two creatures whose power difference decides the effect (exactly two);</li>
 *   <li>artifact or creature tokens the controller controls to copy, each with a different name;</li>
 *   <li>the permanents a {@code ReturnChosenPermanentsToHandEffect} returns (at least its minimum);</li>
 *   <li>up to N matching permanents the controller controls to phase out;</li>
 *   <li>the permanents a {@code ChoosePermanentsEffect} chooses, checked by its handler (minimum, different
 *       qualities, total power, mana to pay for them); when the next player's choice follows, it ends with that
 *       prompt.</li>
 * </ul>
 * An answer is refused while nothing is parked (the first four) and each ends with
 * {@link Epilogue#SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES}.
 */
@Component
@RequiredArgsConstructor
public class ParkedEntryMultiChoiceContinuation
        implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final ChooseTwoCreaturesByPowerDifferenceEffectHandler chooseTwoCreaturesByPowerDifferenceEffectHandler;
    private final CreateTokenCopiesOfChosenDistinctControlledTokensEffectHandler distinctTokenCopyHandler;
    private final ReturnChosenPermanentsToHandEffectHandler returnChosenPermanentsToHandEffectHandler;
    private final PhaseOutUpToNControlledPermanentsEffectHandler phaseOutUpToNControlledPermanentsEffectHandler;
    private final ChoosePermanentsEffectHandler choosePermanentsEffectHandler;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.ChooseTwoCreaturesByPowerDifference.class,
                MultiPermanentChoiceContext.CreateTokenCopiesOfChosenDistinctControlledTokens.class,
                MultiPermanentChoiceContext.ReturnChosenPermanentsToHand.class,
                MultiPermanentChoiceContext.PhaseOutUpToNControlledPermanents.class,
                MultiPermanentChoiceContext.ChoosePermanents.class);
    }

    @Override
    public void validate(GameData gameData, Player player, MultiPermanentChoiceContext context,
                         List<UUID> permanentIds) {
        if (context instanceof MultiPermanentChoiceContext.ChoosePermanents choice) {
            choosePermanentsEffectHandler.validateChoice(gameData, player.getId(), permanentIds, choice);
            return;
        }
        if (context instanceof MultiPermanentChoiceContext.CreateTokenCopiesOfChosenDistinctControlledTokens) {
            List<Permanent> chosen = permanentIds.stream()
                    .map(permanentId -> gameQueryService.findPermanentById(gameData, permanentId))
                    .filter(Objects::nonNull).toList();
            // A single token has no other to differ from; of several, each needs a name (CR 201.2b).
            if (chosen.size() < permanentIds.size() || chosen.size() > 1 && !CardNames.allDifferent(chosen.stream()
                    .map(permanent -> gameQueryService.namesOf(gameData, permanent)).toList())) {
                throw new IllegalStateException("Chosen tokens must have different names");
            }
        }
        if (gameData.pendingEffectResolutionEntry == null) {
            throw new IllegalStateException("No pending effect resolution entry");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        switch (context) {
            case MultiPermanentChoiceContext.ChooseTwoCreaturesByPowerDifference ignored ->
                    chooseTwoCreaturesByPowerDifferenceEffectHandler.completeChoice(gameData, permanentIds, entry);
            case MultiPermanentChoiceContext.CreateTokenCopiesOfChosenDistinctControlledTokens ignored ->
                    distinctTokenCopyHandler.completeChoice(gameData, permanentIds, entry);
            case MultiPermanentChoiceContext.ReturnChosenPermanentsToHand ctx ->
                    returnChosenPermanentsToHandEffectHandler.completeChoice(gameData, entry, permanentIds, ctx);
            case MultiPermanentChoiceContext.PhaseOutUpToNControlledPermanents ctx ->
                    phaseOutUpToNControlledPermanentsEffectHandler.completeChoice(gameData, permanentIds, ctx, entry);
            case MultiPermanentChoiceContext.ChoosePermanents ctx -> {
                if (choosePermanentsEffectHandler.completeMultiChoice(gameData, permanentIds, ctx)) {
                    return Epilogue.NONE;
                }
            }
            default -> throw new IllegalStateException("Not a parked-entry choice: " + context);
        }
        return Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
    }
}
