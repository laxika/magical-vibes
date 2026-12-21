package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.normalfx.AttachTargetAuraToAnotherPermanentOfSameTypeEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.BalduvianWarlordEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseDamageSourceEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChoosePlayerEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.CipherSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.CreateTokenCopyOfChosenCreatureEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.CreateTokenCopyOfChosenPermanentYouControlEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.GainControlOfDefendingPlayerCreatureAndAttackEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.MeldWithNamedCreatureEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.PreventCombatDamageByTargetCreatureIfSharesColorWithChosenPermanentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.PutCounterOnEitherTargetPermanentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.PutSacrificedPermanentCountersAndAttachEquipmentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.TeachSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.TokenCopySupport;
import com.github.laxika.magicalvibes.service.outcome.LossReason;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A permanent or player chosen for the effect, trigger or rule that asked, which that effect's handler carries out
 * (encodes a cipher spell on it, attaches to it, melds with it, copies it, records it, makes it attack, applies the
 * chosen loss replacement, ...). Every one ends with {@link Epilogue#SBA_MAY_THEN_AUTO_PASS}: the answers change the
 * battlefield or what a parked resolution goes on with. The handler's own legality checks that can fail between the
 * prompt and the answer (the parked resolution gone, the permanent no longer its chooser's, an attack target no
 * longer legal) run as {@link #validate}, so a refused answer leaves the prompt waiting.
 */
@Component
public class EffectCompletionChoiceContinuation implements PermanentChoiceContinuation<PermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameOutcomeService gameOutcomeService;
    private final CipherSupport cipherSupport;
    private final TeachSupport teachSupport;
    private final PutSacrificedPermanentCountersAndAttachEquipmentEffectHandler sacrificedEquipmentSupport;
    private final PutCounterOnEitherTargetPermanentEffectHandler putCounterOnEitherTargetEffectHandler;
    private final AttachTargetAuraToAnotherPermanentOfSameTypeEffectHandler attachTargetAuraHandler;
    private final MeldWithNamedCreatureEffectHandler meldWithNamedCreatureEffectHandler;
    private final BalduvianWarlordEffectHandler balduvianWarlordEffectHandler;
    private final CreateTokenCopyOfChosenPermanentYouControlEffectHandler chosenPermanentCopyHandler;
    private final GainControlOfDefendingPlayerCreatureAndAttackEffectHandler gainControlAndAttackHandler;
    private final ChooseDamageSourceEffectHandler chooseDamageSourceEffectHandler;
    private final ChoosePlayerEffectHandler choosePlayerEffectHandler;
    private final CreateTokenCopyOfChosenCreatureEffectHandler esixCreatureCopyHandler;
    private final PreventCombatDamageByTargetCreatureIfSharesColorWithChosenPermanentEffectHandler guardDogsHandler;
    private final TokenCopySupport tokenCopySupport;
    private final ObjectProvider<ResolutionCostPaymentService> resolutionCostPaymentService;

    /** The resolution-cost payment service is looked up when an answer comes: it depends on the input services. */
    public EffectCompletionChoiceContinuation(
            GameQueryService gameQueryService, GameOutcomeService gameOutcomeService, CipherSupport cipherSupport,
            TeachSupport teachSupport,
            PutSacrificedPermanentCountersAndAttachEquipmentEffectHandler sacrificedEquipmentSupport,
            PutCounterOnEitherTargetPermanentEffectHandler putCounterOnEitherTargetEffectHandler,
            AttachTargetAuraToAnotherPermanentOfSameTypeEffectHandler attachTargetAuraHandler,
            MeldWithNamedCreatureEffectHandler meldWithNamedCreatureEffectHandler,
            BalduvianWarlordEffectHandler balduvianWarlordEffectHandler,
            CreateTokenCopyOfChosenPermanentYouControlEffectHandler chosenPermanentCopyHandler,
            GainControlOfDefendingPlayerCreatureAndAttackEffectHandler gainControlAndAttackHandler,
            ChooseDamageSourceEffectHandler chooseDamageSourceEffectHandler,
            ChoosePlayerEffectHandler choosePlayerEffectHandler,
            CreateTokenCopyOfChosenCreatureEffectHandler esixCreatureCopyHandler,
            PreventCombatDamageByTargetCreatureIfSharesColorWithChosenPermanentEffectHandler guardDogsHandler,
            TokenCopySupport tokenCopySupport,
            ObjectProvider<ResolutionCostPaymentService> resolutionCostPaymentService) {
        this.gameQueryService = gameQueryService;
        this.gameOutcomeService = gameOutcomeService;
        this.cipherSupport = cipherSupport;
        this.teachSupport = teachSupport;
        this.sacrificedEquipmentSupport = sacrificedEquipmentSupport;
        this.putCounterOnEitherTargetEffectHandler = putCounterOnEitherTargetEffectHandler;
        this.attachTargetAuraHandler = attachTargetAuraHandler;
        this.meldWithNamedCreatureEffectHandler = meldWithNamedCreatureEffectHandler;
        this.balduvianWarlordEffectHandler = balduvianWarlordEffectHandler;
        this.chosenPermanentCopyHandler = chosenPermanentCopyHandler;
        this.gainControlAndAttackHandler = gainControlAndAttackHandler;
        this.chooseDamageSourceEffectHandler = chooseDamageSourceEffectHandler;
        this.choosePlayerEffectHandler = choosePlayerEffectHandler;
        this.esixCreatureCopyHandler = esixCreatureCopyHandler;
        this.guardDogsHandler = guardDogsHandler;
        this.tokenCopySupport = tokenCopySupport;
        this.resolutionCostPaymentService = resolutionCostPaymentService;
    }

    @Override
    public Set<Class<? extends PermanentChoiceContext>> contextTypes() {
        return Set.of(PermanentChoiceContext.CipherEncode.class,
                PermanentChoiceContext.Teach.class,
                PermanentChoiceContext.AttachSacrificedEquipmentToTarget.class,
                PermanentChoiceContext.PutCounterOnEitherTarget.class,
                PermanentChoiceContext.AttachTargetAuraToAnotherPermanentOfSameType.class,
                PermanentChoiceContext.EumidianWastewakerSacrifice.class,
                PermanentChoiceContext.LossReplacementChoice.class,
                PermanentChoiceContext.MeldPartnerChoice.class,
                PermanentChoiceContext.BalduvianWarlordChoosesAttacker.class,
                PermanentChoiceContext.ChosenPermanentCopyChoice.class,
                PermanentChoiceContext.GainControlOfDefendingPlayerCreatureAndAttack.class,
                PermanentChoiceContext.RecordChosenDamageSource.class,
                PermanentChoiceContext.RecordChosenPlayer.class,
                PermanentChoiceContext.ChosenWithTargetsPlayer.class,
                PermanentChoiceContext.EsixCreatureChoice.class,
                PermanentChoiceContext.GuardDogsPermanentChoice.class,
                PermanentChoiceContext.AnyPlayerPaymentPick.class,
                PermanentChoiceContext.PreparedTokenCopyAttachments.class,
                PermanentChoiceContext.PreparedOpponentTokenCopiesAttacking.class);
    }

    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        switch (context) {
            case PermanentChoiceContext.EumidianWastewakerSacrifice ctx -> {
                if (!gameData.eumidianWastewaker.active
                        || !ctx.playerId().equals(gameData.eumidianWastewaker.currentPlayerId)
                        || !ctx.playerId().equals(gameQueryService.findPermanentController(gameData, chosenId))) {
                    throw new IllegalStateException(
                            "No pending Eumidian Wastewaker sacrifice choice for this permanent");
                }
            }
            case PermanentChoiceContext.MeldPartnerChoice ctx ->
                    meldWithNamedCreatureEffectHandler.checkMeldPartnerChoice(gameData, chosenId, ctx);
            case PermanentChoiceContext.ChosenWithTargetsPlayer ctx ->
                    choosePlayerEffectHandler.checkChosenWithTargets(ctx);
            case PermanentChoiceContext.GuardDogsPermanentChoice ignored ->
                    guardDogsHandler.checkChoice(gameData, chosenId);
            case PermanentChoiceContext.PreparedOpponentTokenCopiesAttacking ctx ->
                    tokenCopySupport.checkOpponentAttackTargetChoice(gameData, chosenId, ctx);
            default -> {
            }
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        switch (context) {
            case PermanentChoiceContext.CipherEncode ignored -> cipherSupport.encode(gameData, chosenId);
            case PermanentChoiceContext.Teach ignored -> teachSupport.teach(gameData, chosenId);
            case PermanentChoiceContext.AttachSacrificedEquipmentToTarget ctx ->
                    sacrificedEquipmentSupport.attachChosenEquipment(gameData, chosenId, ctx);
            case PermanentChoiceContext.PutCounterOnEitherTarget ctx ->
                    putCounterOnEitherTargetEffectHandler.continueCounterPlacement(gameData, chosenId, ctx);
            case PermanentChoiceContext.AttachTargetAuraToAnotherPermanentOfSameType ctx ->
                    attachTargetAuraHandler.attachChosen(gameData, chosenId, ctx);
            // Records the permanent the player chose to sacrifice without sacrificing it yet; the paused trigger
            // asks the next player, and once every player has chosen, all of them are sacrificed together (CR 101.4).
            case PermanentChoiceContext.EumidianWastewakerSacrifice ignored ->
                    gameData.eumidianWastewaker.chosenSacrificeIds.add(chosenId);
            // The losing player picked which loss replacement applies (CR 616.1).
            case PermanentChoiceContext.LossReplacementChoice ctx -> gameOutcomeService.applyChosenLossReplacement(
                    gameData, ctx.playerId(), chosenId, LossReason.valueOf(ctx.lossReason()));
            case PermanentChoiceContext.MeldPartnerChoice ctx ->
                    meldWithNamedCreatureEffectHandler.completeMeldPartnerChoice(gameData, chosenId, ctx);
            case PermanentChoiceContext.BalduvianWarlordChoosesAttacker ctx ->
                    balduvianWarlordEffectHandler.completeChoice(gameData, chosenId, ctx);
            case PermanentChoiceContext.ChosenPermanentCopyChoice ctx ->
                    chosenPermanentCopyHandler.completeChoice(gameData, chosenId, ctx);
            case PermanentChoiceContext.GainControlOfDefendingPlayerCreatureAndAttack ctx ->
                    gainControlAndAttackHandler.completeChoice(gameData, chosenId, ctx);
            case PermanentChoiceContext.RecordChosenDamageSource ignored ->
                    chooseDamageSourceEffectHandler.completeChoice(gameData, chosenId);
            case PermanentChoiceContext.RecordChosenPlayer ctx ->
                    choosePlayerEffectHandler.completeChoice(gameData, chosenId, ctx);
            // A player choice an ability makes with its targets as it is activated (CR 601.2c, 602.2b).
            case PermanentChoiceContext.ChosenWithTargetsPlayer ctx ->
                    choosePlayerEffectHandler.completeChosenWithTargets(gameData, chosenId, ctx);
            case PermanentChoiceContext.EsixCreatureChoice ctx ->
                    esixCreatureCopyHandler.completeChoice(gameData, chosenId, ctx);
            case PermanentChoiceContext.GuardDogsPermanentChoice ignored ->
                    guardDogsHandler.completeChoice(gameData, chosenId);
            case PermanentChoiceContext.AnyPlayerPaymentPick pick ->
                    resolutionCostPaymentService.getObject().completePick(gameData, pick.playerId(), List.of(chosenId));
            case PermanentChoiceContext.PreparedTokenCopyAttachments ctx ->
                    tokenCopySupport.completeTokenCopyAttachmentChoice(gameData, chosenId, ctx);
            case PermanentChoiceContext.PreparedOpponentTokenCopiesAttacking ctx ->
                    tokenCopySupport.completeOpponentAttackTargetChoice(gameData, chosenId, ctx);
            default -> throw new IllegalStateException("Not an effect's permanent or player choice: " + context);
        }
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }
}
