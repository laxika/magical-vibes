package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.networking.message.DeclareAttackersRequest;
import com.github.laxika.magicalvibes.networking.message.DeclareBlockersRequest;
import com.github.laxika.magicalvibes.networking.message.PassPriorityRequest;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityContext;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.service.GameService;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Easy difficulty AI. Uses simple heuristics for spell casting, combat, and scoring.
 */
@Slf4j
public class EasyAiDecisionEngine extends AiDecisionEngine {

    public EasyAiDecisionEngine(UUID gameId, Player aiPlayer, GameRegistry gameRegistry,
                                GameService gameService, GameQueryService gameQueryService,
                                BlockLegalityService blockLegalityService,
                                CombatAttackService combatAttackService,
                                GameActionAvailabilityService actionAvailabilityService,
                                CastingCostService castingCostService,
                                CastingPermissionService castingPermissionService,
                                TargetValidationService targetValidationService,
                                TargetLegalityService targetLegalityService) {
        super(gameId, aiPlayer, gameRegistry, gameService, gameQueryService, blockLegalityService, combatAttackService, actionAvailabilityService, castingCostService, castingPermissionService, targetValidationService, targetLegalityService);
    }

    public EasyAiDecisionEngine(UUID gameId, Player aiPlayer, GameRegistry gameRegistry,
                                AiGameActions gameActions, GameQueryService gameQueryService,
                                BlockLegalityService blockLegalityService,
                                CombatAttackService combatAttackService,
                                GameActionAvailabilityService actionAvailabilityService,
                                CastingCostService castingCostService,
                                CastingPermissionService castingPermissionService,
                                TargetValidationService targetValidationService,
                                TargetLegalityService targetLegalityService) {
        super(gameId, aiPlayer, gameRegistry, gameActions, gameQueryService, blockLegalityService, combatAttackService, actionAvailabilityService, castingCostService, castingPermissionService, targetValidationService, targetLegalityService);
    }

    // ===== Priority / Main Phase =====

    @Override
    protected void handleGameState(GameData gameData) {
        if (!hasPriority(gameData)) {
            return;
        }

        boolean isMainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        boolean isActivePlayer = aiPlayer.getId().equals(gameData.activePlayerId);

        if (isMainPhase && isActivePlayer && gameData.stack.isEmpty()) {
            if (tryPlayLand(gameData)) {
                return;
            }

            if (tryCastSpell(gameData)) {
                return;
            }
        }

        // Try casting an instant outside main phase (any priority window)
        if (tryCastInstant(gameData)) {
            return;
        }

        // Pass priority
        send(() -> gameActions.handlePassPriority(new PassPriorityRequest()));
    }

    protected boolean tryCastSpell(GameData gameData) {
        List<Card> hand = gameData.playerHands.get(aiPlayer.getId());
        if (hand == null) {
            return false;
        }

        ManaPool virtualPool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());

        Set<UUID> legalCastIds = legalHandCastIds(gameData, virtualPool);

        // Score and sort castable spells
        List<int[]> castableSpells = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            Card card = hand.get(i);
            if (card.hasType(CardType.LAND)) {
                continue;
            }
            if (card.hasType(CardType.INSTANT)) {
                continue;
            }
            if (gameData.baseManaCostOf(card) == null) {
                continue;
            }

            if (!isSpellCastable(gameData, card, virtualPool, legalCastIds)) {
                continue;
            }
            int score = scoreCard(gameData, card);
            if (score > 0) {
                castableSpells.add(new int[]{i, score});
            }
        }

        if (castableSpells.isEmpty()) {
            return false;
        }

        // Cast the highest-scored spell
        castableSpells.sort((a, b) -> Integer.compare(b[1], a[1]));
        int cardIndex = castableSpells.get(0)[0];
        SpellCastingPlan plan = buildSpellCastingPlan(gameData, cardIndex, null, false);
        if (plan == null) {
            return false;
        }
        log.info("AI: Casting {}{} in game {}", plan.card().getName(),
                plan.xValue() != null ? " (X=" + plan.xValue() + ")" : "", gameId);
        return executeSpellCast(gameData, plan, "AI (Easy)");
    }

    /**
     * Tries to cast the highest-scored instant from hand. Used outside the main
     * phase so the Easy AI doesn't sit on instants forever.
     */
    private boolean tryCastInstant(GameData gameData) {
        List<Card> hand = gameData.playerHands.get(aiPlayer.getId());
        if (hand == null) {
            return false;
        }

        ManaPool virtualPool = manaManager.buildVirtualManaPool(gameData, aiPlayer.getId());

        Set<UUID> legalCastIds = legalHandCastIds(gameData, virtualPool);

        List<int[]> castableInstants = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            Card card = hand.get(i);
            if (!card.hasType(CardType.INSTANT)) continue;
            if (gameData.baseManaCostOf(card) == null) continue;
            if (EffectResolution.needsSpellTarget(card)) continue; // Can't target spells on stack
            if (!isSpellCastable(gameData, card, virtualPool, legalCastIds)) continue;
            int score = scoreCard(gameData, card);
            if (score > 0) {
                castableInstants.add(new int[]{i, score});
            }
        }

        if (castableInstants.isEmpty()) {
            return false;
        }

        castableInstants.sort((a, b) -> Integer.compare(b[1], a[1]));
        int cardIndex = castableInstants.get(0)[0];
        SpellCastingPlan plan = buildSpellCastingPlan(gameData, cardIndex, null, false);
        if (plan == null) {
            return false;
        }
        log.info("AI: Casting instant {}{} in game {}", plan.card().getName(),
                plan.xValue() != null ? " (X=" + plan.xValue() + ")" : "", gameId);
        return executeInstantCast(gameData, plan, "AI");
    }

    protected int scoreCard(GameData gameData, Card card) {
        int score = gameData.manaValueOf(card) * 10;

        if (card.hasType(CardType.CREATURE)) {
            int power = card.getPower() != null ? card.getPower() : 0;
            int toughness = card.getToughness() != null ? card.getToughness() : 0;
            score += (power + toughness) * 5;

            if (card.getKeywords().contains(Keyword.FLYING)) score += 15;
            if (card.getKeywords().contains(Keyword.FIRST_STRIKE)) score += 10;
            if (card.getKeywords().contains(Keyword.DOUBLE_STRIKE)) score += 20;
            if (card.getKeywords().contains(Keyword.TRAMPLE)) score += 10;
            if (card.getKeywords().contains(Keyword.VIGILANCE)) score += 5;
        } else if (card.hasType(CardType.ENCHANTMENT)) {
            score += 20;
        }

        // Mass damage spells are only beneficial if they kill more opponent creatures than our own
        for (var effect : card.getCastingCostsAndSpellEffects()) {
            if (effect instanceof DealDamageEffect aoe && aoe.sweepsBoard()) {
                // Easy AI only reasons about fixed damage; dynamic amounts (X, event value)
                // estimate as 0, matching the former int-field behavior for X spells.
                int aoeDamage = aoe.damage() instanceof Fixed fixed ? fixed.value() : 0;
                UUID opponentId = AiUtils.getOpponentId(gameData, aiPlayer.getId());
                List<Permanent> oppField = gameData.playerBattlefields.getOrDefault(opponentId, List.of());
                List<Permanent> aiField = gameData.playerBattlefields.getOrDefault(aiPlayer.getId(), List.of());
                long oppKilled = oppField.stream()
                        .filter(p -> gameQueryService.isCreature(gameData, p)
                                && gameQueryService.getEffectiveToughness(gameData, p) <= aoeDamage)
                        .count();
                long aiKilled = aiField.stream()
                        .filter(p -> gameQueryService.isCreature(gameData, p)
                                && gameQueryService.getEffectiveToughness(gameData, p) <= aoeDamage)
                        .count();
                if (oppKilled <= aiKilled) {
                    return 0;
                }
            }
            // "Can't block this turn" is useless without attackers (Panic Attack is legal
            // with zero targets via "up to N").
            if (effect instanceof CantBlockThisTurnEffect) {
                boolean hasAttacker = false;
                for (Permanent perm : gameData.playerBattlefields.getOrDefault(aiPlayer.getId(), List.of())) {
                    if (!gameQueryService.isCreature(gameData, perm)) continue;
                    if (gameQueryService.hasKeyword(gameData, perm, Keyword.DEFENDER)) continue;
                    if (perm.isTapped()) continue;
                    if (perm.isSummoningSick()
                            && !gameQueryService.hasKeyword(gameData, perm, Keyword.HASTE)) continue;
                    hasAttacker = true;
                    break;
                }
                if (!hasAttacker) {
                    return 0;
                }
            }
        }

        return score;
    }

    // ===== Combat =====

    @Override
    protected void handleAttackers(GameData gameData) {
        UUID actingPlayerId = activeDecisionPlayerId(gameData);
        List<Permanent> battlefield = gameData.playerBattlefields.get(actingPlayerId);
        List<Integer> availableIndices = getAttackableIndicesForDecision(gameData, actingPlayerId);
        if (battlefield == null || availableIndices.isEmpty()) {
            sendAttackerDeclaration(new DeclareAttackersRequest(List.of(), null));
            return;
        }

        UUID opponentId = AiUtils.getOpponentId(gameData, actingPlayerId);
        List<Permanent> opponentBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());

        List<Integer> attackerIndices = new ArrayList<>();
        int totalAttackDamage = 0;
        int opponentLife = gameData.getLife(opponentId);

        for (int i : availableIndices) {
            Permanent perm = battlefield.get(i);

            int power = gameQueryService.getEffectivePower(gameData, perm);
            int toughness = gameQueryService.getEffectiveToughness(gameData, perm);

            Permanent bestBlocker = findBestBlocker(gameData, perm, opponentBattlefield);

            boolean shouldAttack = false;
            if (bestBlocker == null) {
                shouldAttack = true;
            } else {
                int blockerPower = gameQueryService.getEffectivePower(gameData, bestBlocker);
                int blockerToughness = gameQueryService.getEffectiveToughness(gameData, bestBlocker);

                if (power >= blockerToughness && blockerPower < toughness) {
                    shouldAttack = true;
                } else if (power >= blockerToughness && gameQueryService.getPermanentManaValue(gameData, perm) < gameQueryService.getPermanentManaValue(gameData, bestBlocker)) {
                    shouldAttack = true;
                }
            }

            if (shouldAttack) {
                attackerIndices.add(i);
                totalAttackDamage += power;
            }
        }

        // Always attack if lethal
        if (totalAttackDamage < opponentLife) {
            int allInDamage = 0;
            for (int i : availableIndices) {
                allInDamage += gameQueryService.getEffectivePower(gameData, battlefield.get(i));
            }
            if (allInDamage >= opponentLife) {
                attackerIndices = new ArrayList<>(availableIndices);
            }
        }

        // Ensure creatures with "attacks each combat if able" are included
        List<Integer> mustAttackIndices = getMustAttackIndicesForDecision(
                gameData, actingPlayerId, availableIndices);
        attackerIndices = enforceMustAttack(attackerIndices, mustAttackIndices);

        // Ensure at least one attacker when forced (e.g. Trove of Temptation)
        attackerIndices = enforceMustAttackWithAtLeastOne(gameData, attackerIndices, availableIndices);

        // Cap attackers to what we can afford given attack tax, and tap mana to pay
        attackerIndices = prepareAttackersForTax(gameData, attackerIndices);

        log.info("AI: Declaring {} attackers in game {}", attackerIndices.size(), gameId);
        sendAttackerDeclaration(new DeclareAttackersRequest(attackerIndices, null));
    }

    @Override
    protected void handleBlockers(GameData gameData) {
        UUID actingPlayerId = activeDecisionPlayerId(gameData);
        List<Permanent> battlefield = gameData.playerBattlefields.get(actingPlayerId);
        UUID opponentId = AiUtils.getOpponentId(gameData, actingPlayerId);
        List<Permanent> opponentBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());

        if (battlefield == null || opponentBattlefield == null) {
            send(() -> gameActions.handleDeclareBlockers(new DeclareBlockersRequest(List.of())));
            return;
        }

        // Collect attackers (skip unblockable ones) and sort by priority:
        //   lure > menace-lure > mustBlockIfAble > regular (power desc).
        // Lure goes first because it forces all able blockers; within lure, menace jumps ahead
        // so a menace+lure attacker claims a legal 2+ pool before a non-menace lure drains it.
        List<int[]> attackers = new ArrayList<>();
        for (int i = 0; i < opponentBattlefield.size(); i++) {
            Permanent perm = opponentBattlefield.get(i);
            if (!perm.isAttacking()) continue;
            if (gameQueryService.hasCantBeBlocked(gameData, perm)) continue;
            attackers.add(new int[]{i,
                    gameQueryService.getEffectivePower(gameData, perm),
                    gameQueryService.getEffectiveToughness(gameData, perm)});
        }

        attackers.sort((a, b) -> {
            Permanent pa = opponentBattlefield.get(a[0]);
            Permanent pb = opponentBattlefield.get(b[0]);
            int lureCmp = Boolean.compare(hasLureEffect(gameData, pb), hasLureEffect(gameData, pa));
            if (lureCmp != 0) return lureCmp;
            int minimumCmp = Integer.compare(
                    AiUtils.minimumBlockersRequiredToBlock(gameData, gameQueryService, pb),
                    AiUtils.minimumBlockersRequiredToBlock(gameData, gameQueryService, pa));
            if (minimumCmp != 0) return minimumCmp;
            int mbCmp = Boolean.compare(hasMustBeBlockedIfAble(gameData, pb),
                                        hasMustBeBlockedIfAble(gameData, pa));
            if (mbCmp != 0) return mbCmp;
            return Integer.compare(b[1], a[1]);
        });

        List<BlockerAssignment> assignments = new ArrayList<>();
        boolean[] blockerUsed = new boolean[battlefield.size()];

        int totalIncomingDamage = attackers.stream().mapToInt(a -> a[1]).sum();
        int myLife = gameData.getLife(actingPlayerId);

        for (int[] attacker : attackers) {
            int attackerIdx = attacker[0];
            int attackerPower = attacker[1];
            int attackerToughness = attacker[2];
            Permanent attackingPerm = opponentBattlefield.get(attackerIdx);
            int minimumBlockers = AiUtils.minimumBlockersRequiredToBlock(
                    gameData, gameQueryService, attackingPerm);
            boolean lure = hasLureEffect(gameData, attackingPerm);
            boolean mustBlock = hasMustBeBlockedIfAble(gameData, attackingPerm);
            boolean lethalIncoming = totalIncomingDamage >= myLife;

            List<Integer> candidates = getAvailableBlockersForAttacker(gameData, battlefield, blockerUsed, attackingPerm);
            List<Integer> obeying = List.of();
            if (mustBlock) {
                // "Must be blocked by an Eldrazi if able": block it with a creature that obeys the requirement when one
                // can; when none can, nothing is required of this attacker.
                obeying = candidates.stream()
                        .filter(blockerIdx -> gameQueryService.obeysAMustBeBlockedRequirement(
                                gameData, attackingPerm, battlefield.get(blockerIdx)))
                        .toList();
                mustBlock = !obeying.isEmpty();
                if (mustBlock && minimumBlockers == 1) {
                    candidates = new ArrayList<>(obeying);
                }
            }
            if (candidates.isEmpty()) continue;
            if (candidates.size() < minimumBlockers) continue;

            List<Integer> chosen;
            if (lure) {
                // Every matching able blocker must block this attacker (filter may narrow).
                chosen = new ArrayList<>();
                for (int blockerIdx : candidates) {
                    if (gameQueryService.isRequiredToBlockByLure(
                            gameData, attackingPerm, battlefield.get(blockerIdx))) {
                        chosen.add(blockerIdx);
                    }
                }
            } else if (minimumBlockers > 1) {
                List<Integer> favorablePair = selectBestFavorablePair(gameData, battlefield, candidates, attackerPower, attackerToughness);
                if (minimumBlockers == 2 && favorablePair != null) {
                    chosen = favorablePair;
                } else if (lethalIncoming || mustBlock) {
                    chosen = pickCheapestBlockers(gameData, battlefield, candidates, minimumBlockers);
                } else {
                    chosen = List.of();
                }
            } else {
                // Non-menace regular attacker.
                int killAndSurviveIdx = findCheapestKillingBlocker(gameData, battlefield, candidates, attackerPower, attackerToughness);
                List<Integer> favorablePair = selectBestFavorablePair(gameData, battlefield, candidates, attackerPower, attackerToughness);
                if (killAndSurviveIdx != -1) {
                    chosen = List.of(killAndSurviveIdx);
                } else if (favorablePair != null) {
                    chosen = favorablePair;
                } else if (lethalIncoming || mustBlock) {
                    chosen = pickCheapestBlockers(gameData, battlefield, candidates, 1);
                } else {
                    chosen = List.of();
                }
            }

            if (chosen.isEmpty()) continue;
            if (mustBlock && !lure && chosen.stream().noneMatch(obeying::contains)) {
                // Under menace one matching blocker obeys "must be blocked by an Eldrazi"; the others may be any
                // creature (CR 509.1c).
                List<Integer> obeyed = new ArrayList<>(chosen);
                obeyed.removeLast();
                obeyed.add(pickCheapestBlockers(gameData, battlefield, obeying, 1).getFirst());
                chosen = obeyed;
            }

            for (int blockerIdx : chosen) {
                assignments.add(new BlockerAssignment(blockerIdx, attackerIdx));
                blockerUsed[blockerIdx] = true;
            }
            totalIncomingDamage -= attackerPower;
        }

        log.info("AI: Declaring {} blockers in game {}", assignments.size(), gameId);
        sendBlockerDeclaration(new DeclareBlockersRequest(assignments));
    }

    private int findCheapestKillingBlocker(GameData gameData, List<Permanent> battlefield,
                                           List<Integer> availableBlockers,
                                           int attackerPower, int attackerToughness) {
        int bestBlockerIdx = -1;
        int bestBlockerValue = Integer.MAX_VALUE;
        for (int j : availableBlockers) {
            Permanent blocker = battlefield.get(j);
            int blockerPower = gameQueryService.getEffectivePower(gameData, blocker);
            int blockerToughness = gameQueryService.getEffectiveToughness(gameData, blocker);
            if (blockerPower >= attackerToughness && attackerPower < blockerToughness) {
                int value = gameQueryService.getPermanentManaValue(gameData, blocker);
                if (value < bestBlockerValue) {
                    bestBlockerIdx = j;
                    bestBlockerValue = value;
                }
            }
        }
        return bestBlockerIdx;
    }

    private boolean hasLureEffect(GameData gameData, Permanent attacker) {
        if (gameData.hasFloatingEffectOnPermanent(attacker.getId(), MustBeBlockedByAllCreaturesEffect.class)) return true;
        boolean hasOnCard = attacker.getCard().getStaticEffects().stream()
                .anyMatch(MustBeBlockedByAllCreaturesEffect.class::isInstance);
        if (hasOnCard) return true;
        return gameQueryService.hasAuraWithEffect(gameData, attacker, MustBeBlockedByAllCreaturesEffect.class);
    }

    /** Whether the attacker has a "must be blocked [by a matching creature] if able" requirement. */
    private boolean hasMustBeBlockedIfAble(GameData gameData, Permanent attacker) {
        return !gameQueryService.mustBeBlockedRequirements(gameData, attacker).isEmpty();
    }

    // ===== Combat Helpers =====

    private Permanent findBestBlocker(GameData gameData, Permanent attacker, List<Permanent> opponentField) {
        Permanent best = null;
        int bestToughness = Integer.MAX_VALUE;

        BlockLegalityContext blockContext = blockLegalityService.createBlockLegalityContext(gameData, opponentField);
        for (Permanent opp : opponentField) {
            if (!blockLegalityService.canBlock(blockContext, opp)) continue;
            if (!blockLegalityService.canBlockAttacker(blockContext, opp, attacker)) continue;

            int oppToughness = gameQueryService.getEffectiveToughness(gameData, opp);
            if (best == null || oppToughness < bestToughness) {
                best = opp;
                bestToughness = oppToughness;
            }
        }
        return best;
    }

    private List<Integer> getAvailableBlockersForAttacker(GameData gameData, List<Permanent> battlefield, boolean[] blockerUsed,
                                                          Permanent attackingPerm) {
        BlockLegalityContext blockContext = blockLegalityService.createBlockLegalityContext(gameData, battlefield);
        List<Integer> available = new ArrayList<>();
        for (int j = 0; j < battlefield.size(); j++) {
            if (blockerUsed[j]) continue;
            Permanent blocker = battlefield.get(j);
            if (!blockLegalityService.canBlock(blockContext, blocker)) continue;
            if (!blockLegalityService.canBlockAttacker(blockContext, blocker, attackingPerm)) continue;
            available.add(j);
        }
        return available;
    }

    private List<Integer> selectBestFavorablePair(GameData gameData, List<Permanent> battlefield, List<Integer> availableBlockers,
                                                   int attackerPower, int attackerToughness) {
        List<Integer> bestPair = null;
        int bestPairValue = Integer.MAX_VALUE;

        for (int a = 0; a < availableBlockers.size(); a++) {
            for (int b = a + 1; b < availableBlockers.size(); b++) {
                int idxA = availableBlockers.get(a);
                int idxB = availableBlockers.get(b);
                Permanent blockerA = battlefield.get(idxA);
                Permanent blockerB = battlefield.get(idxB);

                int powerA = gameQueryService.getEffectivePower(gameData, blockerA);
                int powerB = gameQueryService.getEffectivePower(gameData, blockerB);
                int toughnessA = gameQueryService.getEffectiveToughness(gameData, blockerA);
                int toughnessB = gameQueryService.getEffectiveToughness(gameData, blockerB);

                boolean killsAttacker = powerA + powerB >= attackerToughness;
                boolean oneSurvives = attackerPower < toughnessA || attackerPower < toughnessB;
                if (!killsAttacker || !oneSurvives) continue;

                int value = gameQueryService.getPermanentManaValue(gameData, blockerA) + gameQueryService.getPermanentManaValue(gameData, blockerB);
                if (value < bestPairValue) {
                    bestPair = List.of(idxA, idxB);
                    bestPairValue = value;
                }
            }
        }
        return bestPair;
    }

    private List<Integer> pickCheapestBlockers(GameData gameData, List<Permanent> battlefield, List<Integer> availableBlockers, int count) {
        return availableBlockers.stream()
                .sorted(Comparator.comparingInt(idx -> gameQueryService.getPermanentManaValue(gameData, battlefield.get(idx))))
                .limit(count)
                .toList();
    }
}
