package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.BendOrBreakEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RagingRiverEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.SeparateIntoPilesEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.WhimsOfTheFatesEffectHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The permanents a player puts in a pile when separating permanents into piles: a {@code SeparateIntoPilesEffect}'s
 * Pile 1, Raging River's left pile, Bend or Break's first pile of lands, Whims of the Fates's next pile. Separating
 * chooses no permanent, so every permanent offered may go in either pile. The effect's queued progress takes the
 * answer and asks what comes next; it ends itself ({@link Epilogue#NONE}), except Whims of the Fates, which ends with
 * {@link Epilogue#SBA_MAY_THEN_AUTO_PASS}.
 */
@Component
@RequiredArgsConstructor
public class PileSeparationContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final SeparateIntoPilesEffectHandler separateIntoPilesEffectHandler;
    private final RagingRiverEffectHandler ragingRiverEffectHandler;
    private final BendOrBreakEffectHandler bendOrBreakEffectHandler;
    private final WhimsOfTheFatesEffectHandler whimsOfTheFatesEffectHandler;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.PileSeparation.class,
                MultiPermanentChoiceContext.RagingRiverPileSeparation.class,
                MultiPermanentChoiceContext.BendOrBreakLandSeparation.class,
                MultiPermanentChoiceContext.WhimsOfTheFatesPileSelection.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        return switch (context) {
            case MultiPermanentChoiceContext.PileSeparation ignored -> {
                separateIntoPilesEffectHandler.completeSeparation(gameData, permanentIds);
                yield Epilogue.NONE;
            }
            case MultiPermanentChoiceContext.RagingRiverPileSeparation ignored -> {
                ragingRiverEffectHandler.completeDefendingPlayerChoice(gameData, permanentIds);
                yield Epilogue.NONE;
            }
            case MultiPermanentChoiceContext.BendOrBreakLandSeparation ignored -> {
                bendOrBreakEffectHandler.completeLandSeparation(gameData, permanentIds);
                yield Epilogue.NONE;
            }
            case MultiPermanentChoiceContext.WhimsOfTheFatesPileSelection ignored -> {
                whimsOfTheFatesEffectHandler.completePileSelection(gameData, permanentIds);
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS;
            }
            default -> throw new IllegalStateException("Not a pile separation: " + context);
        };
    }
}
