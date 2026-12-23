package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CastAssist;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationPipeline;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * An answer a spell cast or an ability activation stopped to ask for — a cast step (a face, a mode, a kicker), the cost
 * a resolution cast pays, the kind of counter a counter-removal cost removes next, or how a forage is paid: the cast or
 * activation is made again with the answer and ends itself ({@link Epilogue#NONE}). Only the player making the cast or
 * activation may answer.
 */
@Component
public class CastChoiceContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final ObjectProvider<SpellCastingService> spellCastingService;
    private final ObjectProvider<CastSessionService> castSessionService;
    private final ObjectProvider<AbilityActivationService> abilityActivationService;

    /** The cast and activation services are looked up when an answer comes, as they take part in the answer cycle. */
    public CastChoiceContinuation(ObjectProvider<SpellCastingService> spellCastingService,
                                  ObjectProvider<CastSessionService> castSessionService,
                                  ObjectProvider<AbilityActivationService> abilityActivationService) {
        this.spellCastingService = spellCastingService;
        this.castSessionService = castSessionService;
        this.abilityActivationService = abilityActivationService;
    }

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.CastStepChoice.class, ChoiceContext.CastAlternativeCostChoice.class,
                ChoiceContext.CastCounterTypeChoice.class, ChoiceContext.CastTargetGroupChoice.class,
                ChoiceContext.ActivatedAbilityForageCostChoice.class,
                ChoiceContext.ActivationCounterKindChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        switch (context) {
            case ChoiceContext.CastStepChoice step -> {
                CastSessionService.checkChoice(player, answer.key(), step);
                if (step.asksAssistingPlayer()) {
                    spellCastingService.getObject().checkAssist(gameData, step.face(), new CastAssist(
                            player.getId(), step.answers().get(answer.key())));
                }
            }
            case ChoiceContext.CastAlternativeCostChoice cost -> {
                if (!player.getId().equals(cost.cast().player().getId())) {
                    throw new IllegalStateException("Not your choice");
                }
            }
            case ChoiceContext.CastTargetGroupChoice group -> {
                if (!player.getId().equals(group.cast().player().getId())
                        || !group.groups().containsKey(answer.key())) {
                    throw new IllegalStateException("Not a target group to choose");
                }
            }
            case ChoiceContext.ActivatedAbilityForageCostChoice ignored ->
                    AbilityActivationPipeline.pendingActivationOf(gameData, player);
            case ChoiceContext.ActivationCounterKindChoice ignored ->
                    AbilityActivationPipeline.pendingActivationOf(gameData, player);
            default -> {
            }
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        switch (context) {
            case ChoiceContext.CastStepChoice step -> castSessionService.getObject()
                    .answerChoice(gameData, answer.key(), step);
            case ChoiceContext.CastAlternativeCostChoice cost -> spellCastingService.getObject()
                    .completeCastAlternativeCostChoice(gameData, answer.key(), cost);
            case ChoiceContext.CastCounterTypeChoice counterType -> spellCastingService.getObject()
                    .completeCastCounterTypeChoice(gameData, counterType, answer.key());
            case ChoiceContext.CastTargetGroupChoice group -> spellCastingService.getObject()
                    .completeCastTargetGroupChoice(gameData, group, answer.key());
            case ChoiceContext.ActivatedAbilityForageCostChoice ignored -> abilityActivationService.getObject()
                    .handleForageCostChosen(gameData, player, "Sacrifice a Food".equals(answer.key()));
            case ChoiceContext.ActivationCounterKindChoice kind -> abilityActivationService.getObject()
                    .handleCounterCostKindChosen(gameData, player, kind, answer.key());
            default -> throw new IllegalStateException("Not a cast or activation choice: " + context);
        }
        return Epilogue.NONE;
    }
}
