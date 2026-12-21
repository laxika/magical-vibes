package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationPipeline;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.LibraryChoiceHandlerService;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.spell.CastTargetSupport;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A permanent (or player) a cast or an activation stopped to ask for, made again with the answer; the cast or
 * activation ends itself ({@link Epilogue#NONE}):
 * <ul>
 *   <li>the unblocked attacker library ninjutsu returns (an activation that can't be made asks again and is
 *       refused);</li>
 *   <li>the permanent an activated ability's cost takes, or the payer's own id to choose no more (crew); only while
 *       the payer's activation is pending;</li>
 *   <li>the target an opponent chooses for an activated ability (its second target, or its only one); only by that
 *       opponent, while the ability's source is on the battlefield;</li>
 *   <li>the object a cast's single sacrifice, behold or permission cost takes (CR 601.2b);</li>
 *   <li>the one target of a spell announced step by step, and the next target of a spell an effect casts that takes
 *       several.</li>
 * </ul>
 */
@Component
public class RequestAgainChoiceContinuation implements PermanentChoiceContinuation<PermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final ObjectProvider<LibraryChoiceHandlerService> libraryChoiceHandlerService;
    private final ObjectProvider<AbilityActivationPipeline> abilityActivationPipeline;
    private final ObjectProvider<AbilityActivationService> abilityActivationService;
    private final ObjectProvider<SpellCastingService> spellCastingService;
    private final ObjectProvider<CastSessionService> castSessionService;
    private final ObjectProvider<CastTargetSupport> castTargetSupport;

    /** The cast, activation and search services are looked up when an answer comes, as they take part in its cycle. */
    public RequestAgainChoiceContinuation(GameQueryService gameQueryService,
                                          ObjectProvider<LibraryChoiceHandlerService> libraryChoiceHandlerService,
                                          ObjectProvider<AbilityActivationPipeline> abilityActivationPipeline,
                                          ObjectProvider<AbilityActivationService> abilityActivationService,
                                          ObjectProvider<SpellCastingService> spellCastingService,
                                          ObjectProvider<CastSessionService> castSessionService,
                                          ObjectProvider<CastTargetSupport> castTargetSupport) {
        this.gameQueryService = gameQueryService;
        this.libraryChoiceHandlerService = libraryChoiceHandlerService;
        this.abilityActivationPipeline = abilityActivationPipeline;
        this.abilityActivationService = abilityActivationService;
        this.spellCastingService = spellCastingService;
        this.castSessionService = castSessionService;
        this.castTargetSupport = castTargetSupport;
    }

    @Override
    public Set<Class<? extends PermanentChoiceContext>> contextTypes() {
        return Set.of(PermanentChoiceContext.LibraryNinjutsu.class,
                PermanentChoiceContext.ActivatedAbilityCostChoice.class,
                PermanentChoiceContext.ActivatedAbilityOpponentTarget.class,
                PermanentChoiceContext.ActivatedAbilitySoleOpponentTarget.class,
                PermanentChoiceContext.CastCostChoice.class,
                PermanentChoiceContext.CastStepTargets.class,
                PermanentChoiceContext.FreeCastTargets.class);
    }

    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        switch (context) {
            case PermanentChoiceContext.ActivatedAbilityCostChoice ignored ->
                    AbilityActivationPipeline.pendingActivationOf(gameData, player);
            case PermanentChoiceContext.ActivatedAbilityOpponentTarget target ->
                    checkOpponentChosenTarget(gameData, player, target.choosingPlayerId(), target.sourcePermanentId());
            case PermanentChoiceContext.ActivatedAbilitySoleOpponentTarget target ->
                    checkOpponentChosenTarget(gameData, player, target.choosingPlayerId(), target.sourcePermanentId());
            default -> {
            }
        }
    }

    private void checkOpponentChosenTarget(GameData gameData, Player player, UUID choosingPlayerId,
                                           UUID sourcePermanentId) {
        if (!player.getId().equals(choosingPlayerId)) {
            throw new IllegalStateException("Not the player who chooses this target");
        }
        if (gameQueryService.findPermanentById(gameData, sourcePermanentId) == null) {
            throw new IllegalStateException("Source permanent no longer exists");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        switch (context) {
            case PermanentChoiceContext.LibraryNinjutsu ninjutsu -> libraryChoiceHandlerService.getObject()
                    .completeLibraryNinjutsuChoice(gameData, player, chosenId, ninjutsu);
            case PermanentChoiceContext.ActivatedAbilityCostChoice ignored when chosenId.equals(player.getId()) ->
                    abilityActivationPipeline.getObject().closeCost(gameData, player);
            case PermanentChoiceContext.ActivatedAbilityCostChoice ignored ->
                    abilityActivationPipeline.getObject().answerPermanentCost(gameData, player, chosenId);
            case PermanentChoiceContext.ActivatedAbilityOpponentTarget target -> abilityActivationService.getObject()
                    .handleOpponentChosenTarget(gameData, chosenId, target);
            case PermanentChoiceContext.ActivatedAbilitySoleOpponentTarget target -> abilityActivationService
                    .getObject().handleSoleOpponentChosenTarget(gameData, chosenId, target);
            case PermanentChoiceContext.CastCostChoice cost -> spellCastingService.getObject()
                    .completeCastCostChoice(gameData, cost.cast(), cost.key(), chosenId, null);
            case PermanentChoiceContext.CastStepTargets step -> castSessionService.getObject()
                    .answerTargets(gameData, List.of(chosenId), true, step);
            case PermanentChoiceContext.FreeCastTargets targets -> castTargetSupport.getObject()
                    .answerTarget(gameData, chosenId, targets);
            default -> throw new IllegalStateException("Not a cast or activation's permanent choice: " + context);
        }
        return Epilogue.NONE;
    }
}
