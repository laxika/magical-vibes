package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.spell.CastTargetSupport;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Objects a spell's cast or an ability's activation stopped to have chosen, for its targets or its costs:
 * <ul>
 *   <li>a target group of a spell an effect casts (checked by {@link CastTargetSupport#validateGroupAnswer});</li>
 *   <li>the creatures a convoke spell taps (they and its caster's mana must pay its total cost);</li>
 *   <li>the objects an additional cost takes (a teamwork's creatures with the total power it names, a forage's one
 *       Food or three graveyard cards, CR 701.61a);</li>
 *   <li>the targets a spell divides an amount among (CR 601.2c, 601.2d);</li>
 *   <li>the permanents an activation's cost takes together (checked by the activation);</li>
 *   <li>the targets of a spell's mode an opponent chose, which become its targets at once.</li>
 * </ul>
 * The cast or activation is made again with the answer and ends itself ({@link Epilogue#NONE}); the targets after an
 * opponent's mode end with {@link Epilogue#FINISH}.
 */
@Component
public class CastStepMultiChoiceContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final TargetTriggers targetTriggers;
    private final ObjectProvider<CastSessionService> castSessionService;
    private final ObjectProvider<CastTargetSupport> castTargetSupport;
    private final ObjectProvider<AbilityActivationService> abilityActivationService;

    /** The cast and activation services are looked up when an answer comes, as they take part in the answer cycle. */
    public CastStepMultiChoiceContinuation(GameQueryService gameQueryService, GameLogService gameLogService,
                                           PlayerInputService playerInputService, TargetTriggers targetTriggers,
                                           ObjectProvider<CastSessionService> castSessionService,
                                           ObjectProvider<CastTargetSupport> castTargetSupport,
                                           ObjectProvider<AbilityActivationService> abilityActivationService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.playerInputService = playerInputService;
        this.targetTriggers = targetTriggers;
        this.castSessionService = castSessionService;
        this.castTargetSupport = castTargetSupport;
        this.abilityActivationService = abilityActivationService;
    }

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.FreeCastTargetGroup.class,
                MultiPermanentChoiceContext.CastStepConvoke.class,
                MultiPermanentChoiceContext.CastStepCosts.class,
                MultiPermanentChoiceContext.CastStepDivision.class,
                MultiPermanentChoiceContext.ActivatedAbilityCostPermanents.class,
                MultiPermanentChoiceContext.TargetsAfterOpponentModeChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, MultiPermanentChoiceContext context,
                         List<UUID> permanentIds) {
        switch (context) {
            case MultiPermanentChoiceContext.FreeCastTargetGroup group ->
                    castTargetSupport.getObject().validateGroupAnswer(gameData, group, permanentIds);
            case MultiPermanentChoiceContext.CastStepConvoke convoke ->
                    castSessionService.getObject().validateConvoke(gameData, player.getId(), convoke, permanentIds);
            case MultiPermanentChoiceContext.CastStepCosts costs -> validateCosts(gameData, costs, permanentIds);
            case MultiPermanentChoiceContext.ActivatedAbilityCostPermanents cost -> {
                if (cost.fewest() != null && permanentIds != null && permanentIds.size() < cost.fewest().size()) {
                    throw new IllegalStateException("Must tap at least " + cost.fewest().size()
                            + " permanents (the rest of the cost is paid with mana)");
                }
                abilityActivationService.getObject().validateActivatedAbilityCostPermanents(gameData, player,
                        permanentIds);
            }
            default -> {
            }
        }
    }

    private void validateCosts(GameData gameData, MultiPermanentChoiceContext.CastStepCosts costs,
                               List<UUID> permanentIds) {
        if (costs.minimumTotalPower() > 0 && !permanentIds.isEmpty() && permanentIds.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .mapToInt(permanent -> permanent == null ? 0 : gameQueryService.getEffectivePower(gameData, permanent))
                .sum() < costs.minimumTotalPower()) {
            // Teamwork's creatures must have the total power it names.
            throw new IllegalStateException("The creatures chosen must have total power "
                    + costs.minimumTotalPower() + " or greater");
        }
        if (costs.forage()) {
            // To forage is to exile three graveyard cards or sacrifice a Food (CR 701.61a), never some of each.
            PendingInteraction.MultiPermanentChoice choice =
                    gameData.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
            List<UUID> validCardIds = choice == null ? List.of() : choice.validCardIds();
            long cards = permanentIds.stream().filter(validCardIds::contains).count();
            boolean oneFood = permanentIds.size() == 1 && cards == 0;
            boolean threeCards = cards == ForageCost.GRAVEYARD_CARD_COUNT && permanentIds.size() == cards;
            if (!oneFood && !threeCards) {
                throw new IllegalStateException("Choose a Food to sacrifice or three cards to exile to forage");
            }
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        switch (context) {
            case MultiPermanentChoiceContext.FreeCastTargetGroup ctx ->
                    castTargetSupport.getObject().answerGroup(gameData, ctx, permanentIds);
            case MultiPermanentChoiceContext.CastStepConvoke ctx ->
                    castSessionService.getObject().answerConvoke(gameData, permanentIds, ctx);
            case MultiPermanentChoiceContext.CastStepCosts ctx ->
                    castSessionService.getObject().answerCosts(gameData, permanentIds, ctx);
            case MultiPermanentChoiceContext.CastStepDivision ctx -> answerDivision(gameData, permanentIds, ctx);
            case MultiPermanentChoiceContext.ActivatedAbilityCostPermanents ignored ->
                    abilityActivationService.getObject().answerActivatedAbilityCostPermanents(gameData, player,
                            permanentIds);
            case MultiPermanentChoiceContext.TargetsAfterOpponentModeChoice ctx -> {
                targetAfterOpponentMode(gameData, player.getId(), permanentIds, ctx);
                return Epilogue.FINISH;
            }
            default -> throw new IllegalStateException("Not a cast or activation multi-permanent choice: " + context);
        }
        return Epilogue.NONE;
    }

    /**
     * Takes the targets a cast-session spell divides its amount among (CR 601.2c): none divides nothing, a single
     * target gets the whole amount, as many targets as the amount get one each, the only division where each gets at
     * least one, and other targets go on to how much each gets (CR 601.2d).
     */
    private void answerDivision(GameData gameData, List<UUID> targetIds,
                                MultiPermanentChoiceContext.CastStepDivision context) {
        CastSessionService castSession = castSessionService.getObject();
        if (targetIds.isEmpty() || targetIds.size() == 1 && !context.allowsPartialDistribution()) {
            castSession.answerDivision(gameData, targetIds.isEmpty() ? Map.of()
                    : Map.of(targetIds.getFirst(), context.total()), context.targets());
            return;
        }
        if (targetIds.size() == context.total() && !context.allowsPartialDistribution()) {
            Map<UUID, Integer> oneEach = new LinkedHashMap<>();
            targetIds.forEach(targetId -> oneEach.put(targetId, 1));
            castSession.answerDivision(gameData, oneEach, context.targets());
            return;
        }
        UUID controllerId = context.targets().cast().player().getId();
        playerInputService.beginCounterDistributionAssignmentChoice(gameData, controllerId,
                new ChoiceContext.CounterDistributionAssignment(
                        new ChoiceContext.CounterDistributionAssignment.Spell(context.targets(), context.face(),
                                context.effects()),
                        context.counterType(), targetIds, context.total(), context.allowsPartialDistribution()));
    }

    /**
     * Records the targets a spell's controller chose after an opponent chose the spell's mode (Fatal Lore; CR 601.2c):
     * they become the spell's targets, each a permanent that player controls, checked again as it resolves against
     * the mode's target filter (CR 608.2b).
     * The "becomes the target" and crime events happen now, as the spell's casting completes.
     */
    private void targetAfterOpponentMode(GameData gameData, UUID playerId, List<UUID> permanentIds,
                                         MultiPermanentChoiceContext.TargetsAfterOpponentModeChoice ctx) {
        StackEntry spell = gameData.stack.stream()
                .filter(entry -> entry.isIdentifiedBy(ctx.stackEntryId()))
                .findFirst()
                .orElse(null);
        if (spell == null) {
            return;
        }
        spell.setDeclaredTargetIds(permanentIds);
        spell.setTargetFilter(ctx.targetFilter());
        permanentIds.forEach(id -> spell.getTargetControllersAtCast().put(id, ctx.targetControllerId()));
        String playerName = gameData.playerIdToName.get(playerId);
        GameText targets = GameText.join(permanentIds.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(Objects::nonNull)
                .map(permanent -> FaceDownVisibility.ref(gameData, permanent))
                .toList(), ", ", "");
        gameLogService.append(gameData, permanentIds.isEmpty()
                ? GameLog.text(playerName + " chooses no targets.")
                : GameLog.builder().text(playerName + " targets ").text(targets).text(".").build());
        if (!permanentIds.isEmpty()) {
            ActionEvents.crimeCommitted(gameData, spell);
            targetTriggers.checkTargetChoiceTriggers(gameData, spell);
        }
    }
}
