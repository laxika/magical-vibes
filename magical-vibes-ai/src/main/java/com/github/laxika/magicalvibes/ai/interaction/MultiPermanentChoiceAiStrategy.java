package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import lombok.extern.slf4j.Slf4j;

import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesWithTotalPowerCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Answers multi-permanent-or-player selections: the AI prefers the opponent's strongest
 * permanents (by effective power), falling back to the first valid targets (permanents, players, then cards, as
 * in a vote over graveyard cards) when none are the opponent's permanents; an ETB target group limited to one card
 * per graveyard falls back to the first offered card of each graveyard. Exact-count untap choices fill any remaining mandatory slots from the
 * valid permanents. Power-limited keep choices use the permanents' effective power and never
 * submit a selection above the limit. A "for each player, target permanent that player controls" trigger takes
 * exactly one valid permanent of every player. A free cast's target group, and a cast's division, gets at least its
 * least number of targets (a division of beneficial counters going on the AI's own biggest creatures), and a cast's
 * additional cost the
 * least valuable permanents it must take, then the cards offered, and teamwork its most powerful creatures until
 * they reach its power; a forage its three cheapest graveyard cards when offered, else a Food.
 */
@Slf4j
class MultiPermanentChoiceAiStrategy implements AiInteractionStrategy<PendingInteraction.MultiPermanentChoice> {

    @Override
    public Class<PendingInteraction.MultiPermanentChoice> handledType() {
        return PendingInteraction.MultiPermanentChoice.class;
    }

    @Override
    public void answer(PendingInteraction.MultiPermanentChoice interaction, AiInteractionContext ctx) throws Exception {
        if (!ctx.aiPlayerId().equals(interaction.playerId())) {
            return;
        }

        List<UUID> validPermanentIds = interaction.validIds();
        List<UUID> validPlayerIds = interaction.validPlayerIds();
        List<UUID> validCardIds = interaction.validCardIds();
        if ((validPermanentIds == null || validPermanentIds.isEmpty())
                && (validPlayerIds == null || validPlayerIds.isEmpty())
                && (validCardIds == null || validCardIds.isEmpty())) {
            return;
        }

        GameData gameData = ctx.gameData();
        List<Permanent> opponentField = gameData.getOpponentBattlefield(ctx.aiPlayerId());

        List<UUID> chosen;
        if (interaction.context() instanceof MultiPermanentChoiceContext.ChoosePermanents choice) {
            chosen = ChosenPermanentsAiChoice.choose(ctx, choice.effect(), validPermanentIds,
                    validCardIds == null ? List.of() : validCardIds, choice.minimum(), interaction.maxCount());
        } else if (interaction.context() instanceof MultiPermanentChoiceContext.StackedDividedDamageTargets divided
                && divided.prevention()) {
            chosen = validPlayerIds != null && validPlayerIds.contains(ctx.aiPlayerId())
                    ? List.of(ctx.aiPlayerId())
                    : validPermanentIds == null || validPermanentIds.isEmpty()
                            ? List.of(validPlayerIds.getFirst())
                            : List.of(validPermanentIds.getFirst());
        } else if (interaction.context() instanceof MultiPermanentChoiceContext.StackedDividedDamageTargets divided
                && isBeneficialCounter(divided.counterType())
                || interaction.context() instanceof MultiPermanentChoiceContext.CastStepDivision castDivision
                && isBeneficialCounter(castDivision.counterType())) {
            // +1/+1 counters go on the AI's own biggest creatures.
            chosen = gameData.playerBattlefields.getOrDefault(ctx.aiPlayerId(), List.of()).stream()
                    .filter(p -> validPermanentIds != null && validPermanentIds.contains(p.getId()))
                    .sorted(Comparator.comparingInt(
                            (Permanent p) -> ctx.gameQueryService().getEffectivePower(gameData, p)).reversed())
                    .limit(interaction.maxCount())
                    .map(Permanent::getId)
                    .toList();
            if (chosen.isEmpty() && validPermanentIds != null && !validPermanentIds.isEmpty()) {
                chosen = List.of(validPermanentIds.getFirst());
            }
        } else if (interaction.context() instanceof MultiPermanentChoiceContext.CastStepCosts costs
                && costs.forage() && validCardIds != null && validCardIds.size() >= ForageCost.GRAVEYARD_CARD_COUNT) {
            // A forage exiles its three cheapest graveyard cards rather than sacrifice a Food.
            chosen = validCardIds.stream()
                    .map(id -> gameData.playerGraveyards.getOrDefault(ctx.aiPlayerId(), List.of()).stream()
                            .filter(card -> card.getId().equals(id)).findFirst().orElse(null))
                    .filter(java.util.Objects::nonNull)
                    .sorted(Comparator.comparingInt(gameData::manaValueOf))
                    .limit(ForageCost.GRAVEYARD_CARD_COUNT)
                    .map(com.github.laxika.magicalvibes.model.Card::getId)
                    .toList();
        } else if (interaction.context() instanceof MultiPermanentChoiceContext.CastStepConvoke convoke) {
            // Taps as few creatures for convoke as the mana leaves unpaid, a set the cast offered as paying it.
            chosen = convoke.fewest();
        } else if (interaction.context() instanceof MultiPermanentChoiceContext.CastStepCosts costs) {
            // Teamwork's creatures the most powerful first, until they reach its power; otherwise as few of the
            // least valuable permanents as the cost needs, then cards (a behold's hand cards, an exiled card).
            List<UUID> permanents = validPermanentIds == null ? List.of() : validPermanentIds;
            chosen = new ArrayList<>(costs.minimumTotalPower() > 0 && costs.minimum() > 0
                    ? creaturesReachingPower(permanents, ctx, costs.minimumTotalPower())
                    : leastValuable(permanents, ctx, costs.minimum()));
            for (UUID cardId : validCardIds == null ? List.<UUID>of() : validCardIds) {
                if (chosen.size() >= costs.minimum()) {
                    break;
                }
                chosen.add(cardId);
            }
        } else if (interaction.context() instanceof MultiPermanentChoiceContext.ResolutionCostPayment payment
                && payment.cost() instanceof SacrificeCreaturesWithTotalPowerCost power) {
            chosen = creaturesReachingPower(validPermanentIds, ctx, power.totalPower());
        } else if (interaction.context() instanceof MultiPermanentChoiceContext.AttackTriggerTargets targets
                && targets.pending().sourceCard() != null
                && targets.pending().sourceCard().getMultiTargetConstraint() == MultiTargetConstraint.ONE_PER_PLAYER) {
            chosen = onePermanentPerPlayer(validPermanentIds, ctx);
        } else {
            chosen = opponentField.stream()
                    .filter(p -> validPermanentIds != null && validPermanentIds.contains(p.getId()))
                    .sorted(Comparator.comparingInt(
                            (Permanent p) -> ctx.gameQueryService().getEffectivePower(gameData, p)).reversed())
                    .limit(interaction.maxCount())
                    .map(Permanent::getId)
                    .toList();
            if (interaction.context()
                    instanceof MultiPermanentChoiceContext.UntapPermanentsForAmount exactChoice) {
                chosen = fillRequiredPermanents(chosen, validPermanentIds, exactChoice.requiredCount());
            }
            if (chosen.isEmpty()
                    && interaction.context() instanceof MultiPermanentChoiceContext.StackedDividedDamageTargets
                    && validPlayerIds != null) {
                chosen = validPlayerIds.stream()
                        .filter(id -> !id.equals(ctx.aiPlayerId()))
                        .limit(interaction.maxCount())
                        .toList();
            }
            if (chosen.isEmpty()) {
                List<UUID> validTargets = new ArrayList<>();
                if (validPermanentIds != null) {
                    validTargets.addAll(validPermanentIds);
                }
                if (validPlayerIds != null) {
                    validTargets.addAll(validPlayerIds);
                }
                if (validCardIds != null) {
                    validTargets.addAll(onePerGraveyardIfLimited(interaction, validCardIds, ctx));
                }
                chosen = validTargets.stream().limit(interaction.maxCount()).toList();
            }
        }

        if (interaction.context() instanceof MultiPermanentChoiceContext.FreeCastTargetGroup group) {
            chosen = atLeast(chosen, group.minTargets(), validPermanentIds, validPlayerIds, validCardIds);
        }
        if (interaction.context() instanceof MultiPermanentChoiceContext.CastStepDivision division) {
            chosen = atLeast(chosen, division.minimumTargets(), validPermanentIds, validPlayerIds, validCardIds);
        }

        log.info("AI: Choosing {} permanents or players in game {}", chosen.size(), ctx.gameId());
        ctx.gameActions().answerInteraction(new InteractionAnswer.PermanentsChosen(chosen));
    }

    /**
     * The {@code count} offered permanents worth least, by mana value and then effective power: what a cast's
     * additional cost takes, no more than it must.
     */
    private static List<UUID> leastValuable(List<UUID> validPermanentIds, AiInteractionContext ctx, int count) {
        GameData gameData = ctx.gameData();
        return validPermanentIds.stream()
                .map(id -> ctx.gameQueryService().findPermanentById(gameData, id))
                .filter(java.util.Objects::nonNull)
                .sorted(Comparator.comparingInt((Permanent p) -> gameData.manaValueOf(p.getCard()))
                        .thenComparingInt(p -> ctx.gameQueryService().getEffectivePower(gameData, p)))
                .limit(count)
                .map(Permanent::getId)
                .toList();
    }

    /**
     * {@code chosen} filled up to {@code minimum} from the offered permanents, players and cards in turn: a free
     * cast's target group the engine refuses with fewer targets than its least number.
     */
    private static List<UUID> atLeast(List<UUID> chosen, int minimum, List<UUID> validPermanentIds,
                                      List<UUID> validPlayerIds, List<UUID> validCardIds) {
        List<UUID> filled = new ArrayList<>(chosen);
        for (List<UUID> offered : java.util.Arrays.asList(validPermanentIds, validPlayerIds, validCardIds)) {
            if (offered == null) {
                continue;
            }
            for (UUID id : offered) {
                if (filled.size() >= minimum) {
                    return List.copyOf(filled);
                }
                if (!filled.contains(id)) {
                    filled.add(id);
                }
            }
        }
        return List.copyOf(filled);
    }

    /**
     * The offered graveyard cards an ETB target group may take together: a source limited to one target per
     * graveyard (Mysterious Stranger's {@link MultiTargetConstraint#ONE_PER_CONTROLLER_IF_ABLE}, or
     * {@link MultiTargetConstraint#AT_MOST_ONE_PER_CONTROLLER}) keeps only the first offered card of each
     * graveyard, which still covers every graveyard holding an offered card.
     */
    private static List<UUID> onePerGraveyardIfLimited(PendingInteraction.MultiPermanentChoice interaction,
            List<UUID> validCardIds, AiInteractionContext ctx) {
        PermanentChoiceContext.ETBTokenMultiTargetTrigger pending = switch (interaction.context()) {
            case MultiPermanentChoiceContext.EtbGraveyardCardTargetGroup group -> group.pending();
            case MultiPermanentChoiceContext.EtbPlayerTargetGroup group -> group.pending();
            case null, default -> null;
        };
        if (pending == null || pending.sourceCard() == null) {
            return validCardIds;
        }
        MultiTargetConstraint constraint = pending.sourceCard().getMultiTargetConstraint();
        if (constraint != MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER
                && constraint != MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE) {
            return validCardIds;
        }
        Set<UUID> graveyardOwners = new HashSet<>();
        List<UUID> kept = new ArrayList<>();
        for (UUID cardId : validCardIds) {
            UUID owner = ctx.gameQueryService().findGraveyardOwnerById(ctx.gameData(), cardId);
            if (owner == null || graveyardOwners.add(owner)) {
                kept.add(cardId);
            }
        }
        return kept;
    }

    /**
     * "For each player, ... target permanent that player controls" (Turf War, Vaevictis Asmadi, the Dire): exactly one
     * of the valid permanents of every player, in turn order — each opponent's strongest by effective power and the
     * AI's own weakest, as the engine rejects any answer that misses a player or doubles one up.
     */
    private static List<UUID> onePermanentPerPlayer(List<UUID> validPermanentIds, AiInteractionContext ctx) {
        GameData gameData = ctx.gameData();
        List<UUID> chosen = new ArrayList<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            Comparator<Permanent> byPower = Comparator.comparingInt(
                    (Permanent p) -> ctx.gameQueryService().getEffectivePower(gameData, p));
            gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                    .filter(p -> validPermanentIds != null && validPermanentIds.contains(p.getId()))
                    .min(playerId.equals(ctx.aiPlayerId()) ? byPower : byPower.reversed())
                    .ifPresent(p -> chosen.add(p.getId()));
        }
        return List.copyOf(chosen);
    }

    /** The fewest of the valid creatures whose total power reaches {@code totalPower}: the most powerful first. */
    private List<UUID> creaturesReachingPower(List<UUID> validPermanentIds, AiInteractionContext ctx, int totalPower) {
        GameData gameData = ctx.gameData();
        List<UUID> chosen = new ArrayList<>();
        int power = 0;
        for (UUID id : validPermanentIds.stream()
                .sorted(Comparator.comparingInt((UUID candidate) -> ctx.gameQueryService().getEffectivePower(gameData,
                        ctx.gameQueryService().findPermanentById(gameData, candidate))).reversed())
                .toList()) {
            if (power >= totalPower) {
                break;
            }
            power += ctx.gameQueryService().getEffectivePower(gameData,
                    ctx.gameQueryService().findPermanentById(gameData, id));
            chosen.add(id);
        }
        return chosen;
    }

    private List<UUID> fillRequiredPermanents(List<UUID> preferred, List<UUID> validIds, int requiredCount) {
        if (preferred.size() >= requiredCount || validIds == null) {
            return preferred;
        }

        List<UUID> chosen = new ArrayList<>(preferred);
        for (UUID validId : validIds) {
            if (chosen.size() == requiredCount) {
                break;
            }
            if (!chosen.contains(validId)) {
                chosen.add(validId);
            }
        }
        return List.copyOf(chosen);
    }

    private static boolean isBeneficialCounter(CounterType counterType) {
        return counterType != null
                && counterType != CounterType.MINUS_ONE_MINUS_ONE
                && counterType != CounterType.MINUS_TWO_MINUS_ONE;
    }
}
