package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChangeTargetOfTargetSpellToSourceEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.CreateTokenAttachedToTargetEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.CreateTokenCopyOfTargetPermanentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.DemonstrateEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.DrawDiscardAndConniveEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.EachFightsADifferentOneEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExploreEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.GrantKeywordToChosenCreatureUntilEndOfTurnEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.PutKeywordCountersOnControlledCreaturesThenPutPlusOneCountersOnSourceEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RedHerringExchangeEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RemoveAllMireCountersFromChosenLandEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RemoveCounterFromChosenOwnPermanentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RevealUntilCardPredicateRestOnBottomRandomEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RingTemptsYouEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.TurnOwnCreatureFaceUpEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ZndrsplatsJudgmentEffectHandler;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * A permanent or player chosen in the middle of a resolving effect, which that effect's handler takes and goes on
 * with:
 * <ul>
 *   <li>which creature explores (CR 701.44d) or connives next, the spell retargeted to the source, the creature that
 *       gains a keyword or a keyword counter, the Ring-bearer, the entered creature a token copies or is attached to,
 *       the next fight pairing, the face-down permanent turned face up, the permanent a counter is removed from and
 *       Cyclopean Tomb's land; these end with {@link Epilogue#SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES} (nothing, when
 *       the counter removal asked which kind of counter: {@link Epilogue#NONE});</li>
 *   <li>Red Herring's exchange and Zndrsplt's Judgment's creature, ending with {@link Epilogue#MAY_THEN_AUTO_PASS}
 *       once nothing more is asked; the attack target of a creature revealed onto the battlefield and the opponent
 *       who copies a demonstrated spell, ending with {@link Epilogue#MAY_THEN_AUTO_PASS}.</li>
 * </ul>
 * The handlers' checks that can fail between the prompt and the answer (the parked resolution gone, the chosen
 * creature no longer one the effect allows) run as {@link #validate}, so a refused answer leaves the prompt waiting.
 */
@Component
@RequiredArgsConstructor
public class ResolutionStepChoiceContinuation implements PermanentChoiceContinuation<PermanentChoiceContext> {

    private final ExploreEffectHandler exploreEffectHandler;
    private final ChangeTargetOfTargetSpellToSourceEffectHandler changeTargetOfTargetSpellToSourceEffectHandler;
    private final DrawDiscardAndConniveEffectHandler drawDiscardAndConniveEffectHandler;
    private final GrantKeywordToChosenCreatureUntilEndOfTurnEffectHandler grantChosenCreatureKeywordEffectHandler;
    private final PutKeywordCountersOnControlledCreaturesThenPutPlusOneCountersOnSourceEffectHandler
            kathrilEffectHandler;
    private final RingTemptsYouEffectHandler ringTemptsYouEffectHandler;
    private final CreateTokenCopyOfTargetPermanentEffectHandler createTokenCopyOfTargetPermanentEffectHandler;
    private final EachFightsADifferentOneEffectHandler eachFightsADifferentOneEffectHandler;
    private final CreateTokenAttachedToTargetEffectHandler createTokenAttachedToTargetEffectHandler;
    private final TurnOwnCreatureFaceUpEffectHandler turnOwnCreatureFaceUpEffectHandler;
    private final RemoveCounterFromChosenOwnPermanentEffectHandler removeCounterFromChosenOwnPermanentEffectHandler;
    private final RemoveAllMireCountersFromChosenLandEffectHandler removeAllMireCountersFromChosenLandEffectHandler;
    private final RedHerringExchangeEffectHandler redHerringExchangeEffectHandler;
    private final ZndrsplatsJudgmentEffectHandler zndrsplatsJudgmentEffectHandler;
    private final RevealUntilCardPredicateRestOnBottomRandomEffectHandler revealUntilCardHandler;
    private final DemonstrateEffectHandler demonstrateEffectHandler;
    private final ObjectProvider<InputCompletionService> inputCompletionService;

    @Override
    public Set<Class<? extends PermanentChoiceContext>> contextTypes() {
        return Set.of(PermanentChoiceContext.ExploreOrderChoice.class,
                PermanentChoiceContext.ChangeSpellTargetToSource.class,
                PermanentChoiceContext.ConniveOrderChoice.class,
                PermanentChoiceContext.ChooseOwnCreatureGrantKeyword.class,
                PermanentChoiceContext.KathrilKeywordCounterChoice.class,
                PermanentChoiceContext.RingBearerChoice.class,
                PermanentChoiceContext.CreateTokenCopyOfOneOfTriggeringPermanents.class,
                PermanentChoiceContext.FightPairing.class,
                PermanentChoiceContext.CreateTokenAttachedToOneOfTriggeringPermanents.class,
                PermanentChoiceContext.TurnOwnCreatureFaceUp.class,
                PermanentChoiceContext.RemoveCounterFromChosenOwnPermanent.class,
                PermanentChoiceContext.CyclopeanTombUpkeepLandChoice.class,
                PermanentChoiceContext.RedHerringExchange.class,
                PermanentChoiceContext.ZndrsplatsJudgmentCreatureChoice.class,
                PermanentChoiceContext.RevealUntilCardPredicateAttackTarget.class,
                PermanentChoiceContext.DemonstrateOpponentChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        switch (context) {
            case PermanentChoiceContext.ChooseOwnCreatureGrantKeyword ignored ->
                    grantChosenCreatureKeywordEffectHandler.checkChoice(gameData, chosenId);
            case PermanentChoiceContext.KathrilKeywordCounterChoice ignored -> kathrilEffectHandler.checkChoice(gameData);
            case PermanentChoiceContext.CreateTokenCopyOfOneOfTriggeringPermanents ignored ->
                    createTokenCopyOfTargetPermanentEffectHandler.checkTriggeringPermanentChoice(gameData, chosenId);
            case PermanentChoiceContext.FightPairing ignored -> {
                if (gameData.pendingEffectResolutionEntry == null) {
                    throw new IllegalStateException("No effect is waiting for a fight pairing");
                }
            }
            case PermanentChoiceContext.CreateTokenAttachedToOneOfTriggeringPermanents ctx ->
                    createTokenAttachedToTargetEffectHandler.checkTriggeringPermanentChoice(gameData, chosenId, ctx);
            case PermanentChoiceContext.TurnOwnCreatureFaceUp ctx ->
                    turnOwnCreatureFaceUpEffectHandler.checkChoice(gameData, chosenId, ctx.creaturesOnly());
            default -> {
            }
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        switch (context) {
            case PermanentChoiceContext.ExploreOrderChoice ctx ->
                    exploreEffectHandler.completeOrderChoice(gameData, chosenId, ctx);
            case PermanentChoiceContext.ChangeSpellTargetToSource ctx ->
                    changeTargetOfTargetSpellToSourceEffectHandler.completeChoice(gameData, chosenId, ctx);
            case PermanentChoiceContext.ConniveOrderChoice ctx ->
                    drawDiscardAndConniveEffectHandler.completeOrderChoice(gameData, chosenId, ctx);
            case PermanentChoiceContext.ChooseOwnCreatureGrantKeyword ctx ->
                    grantChosenCreatureKeywordEffectHandler.completeChoice(gameData, chosenId, ctx);
            case PermanentChoiceContext.KathrilKeywordCounterChoice ctx ->
                    kathrilEffectHandler.completeChoice(gameData, chosenId, ctx);
            case PermanentChoiceContext.RingBearerChoice ctx -> {
                ringTemptsYouEffectHandler.completeChoice(gameData, chosenId, ctx);
                // The tempting effect goes on at once; the ending below then finds it finished, or stopped again.
                inputCompletionService.getObject().resumeParkedResolutionThen(gameData, Epilogue.NONE);
            }
            case PermanentChoiceContext.CreateTokenCopyOfOneOfTriggeringPermanents ignored ->
                    createTokenCopyOfTargetPermanentEffectHandler.completeTriggeringPermanentChoice(gameData, chosenId);
            case PermanentChoiceContext.FightPairing ctx ->
                    eachFightsADifferentOneEffectHandler.completePairing(gameData, chosenId, ctx);
            case PermanentChoiceContext.CreateTokenAttachedToOneOfTriggeringPermanents ctx ->
                    createTokenAttachedToTargetEffectHandler.completeTriggeringPermanentChoice(gameData, chosenId, ctx);
            case PermanentChoiceContext.TurnOwnCreatureFaceUp ctx ->
                    turnOwnCreatureFaceUpEffectHandler.completeChoice(gameData, chosenId, ctx.creaturesOnly());
            case PermanentChoiceContext.RemoveCounterFromChosenOwnPermanent ctx -> {
                removeCounterFromChosenOwnPermanentEffectHandler.completeChoice(gameData, chosenId, ctx);
                if (gameData.interaction.isAwaitingInput()) {
                    return Epilogue.NONE;
                }
            }
            case PermanentChoiceContext.CyclopeanTombUpkeepLandChoice ctx ->
                    removeAllMireCountersFromChosenLandEffectHandler.completeChoice(gameData, chosenId, ctx);
            case PermanentChoiceContext.RedHerringExchange ctx -> {
                redHerringExchangeEffectHandler.completeChoice(gameData, chosenId, ctx);
                return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.MAY_THEN_AUTO_PASS;
            }
            case PermanentChoiceContext.ZndrsplatsJudgmentCreatureChoice ctx -> {
                zndrsplatsJudgmentEffectHandler.completeCreatureChoice(gameData, chosenId, ctx);
                return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.MAY_THEN_AUTO_PASS;
            }
            case PermanentChoiceContext.RevealUntilCardPredicateAttackTarget ctx -> {
                revealUntilCardHandler.completeAttackTargetChoice(gameData, chosenId, ctx);
                return Epilogue.MAY_THEN_AUTO_PASS;
            }
            case PermanentChoiceContext.DemonstrateOpponentChoice ctx -> {
                demonstrateEffectHandler.completeOpponentChoice(gameData, chosenId, ctx);
                return Epilogue.MAY_THEN_AUTO_PASS;
            }
            default -> throw new IllegalStateException("Not a resolution step's permanent choice: " + context);
        }
        return Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
    }
}
