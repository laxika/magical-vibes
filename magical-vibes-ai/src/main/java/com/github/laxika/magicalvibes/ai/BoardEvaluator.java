package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardDrawingEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DamageDealingEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyAllPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedCreatureCantAttackOrBlockEffect;
import com.github.laxika.magicalvibes.model.effect.KeywordGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.RemovalEffect;
import com.github.laxika.magicalvibes.model.effect.RemovalKind;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;

import com.github.laxika.magicalvibes.service.trigger.WatchedAbilities;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Read-only evaluation function that scores a game state from the AI's perspective.
 * Higher scores are better for the AI player.
 */
public class BoardEvaluator {

    private static final double LIFE_WEIGHT = 2.0;
    private static final double CARD_ADVANTAGE_WEIGHT = 6.0;
    private static final double CREATURE_WEIGHT = 1.0;
    private static final double MANA_TEMPO_WEIGHT = 4.0;
    private static final double NON_CREATURE_PERMANENT_WEIGHT = 1.0;
    private static final double LOW_LIFE_BONUS = 10.0;
    private static final double GAME_OVER_SCORE = 100000.0;

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final AmountEvaluationService amountEvaluationService;

    public BoardEvaluator(GameQueryService gameQueryService) {
        this.predicateEvaluationService = new PredicateEvaluationService(gameQueryService);
        this.gameQueryService = gameQueryService;
        this.amountEvaluationService = new AmountEvaluationService(predicateEvaluationService, gameQueryService);
    }

    /**
     * Evaluates the board state from the perspective of the given player.
     * Returns a score where higher is better for the AI.
     */
    public double evaluate(GameData gameData, UUID aiPlayerId) {
        return evaluateInQueryScope(gameData, aiPlayerId, true);
    }

    /**
     * Evaluates an MCTS horizon as though marked damage has reached cleanup. Actual kills remain
     * fully represented because the destroyed creature is absent from the battlefield.
     */
    public double evaluateMctsHorizon(GameData gameData, UUID aiPlayerId) {
        return evaluateInQueryScope(gameData, aiPlayerId, false);
    }

    private double evaluateInQueryScope(GameData gameData, UUID aiPlayerId, boolean countMarkedDamage) {
        return gameQueryService.withQueryScope(gameData,
                () -> evaluateWithinQueryScope(gameData, aiPlayerId, countMarkedDamage));
    }

    private double evaluateWithinQueryScope(
            GameData gameData, UUID aiPlayerId, boolean countMarkedDamage) {
        UUID opponentId = getOpponentId(gameData, aiPlayerId);

        int aiLife = gameData.getLife(aiPlayerId);
        int oppLife = gameData.getLife(opponentId);
        int aiPoison = gameData.playerPoisonCounters.getOrDefault(aiPlayerId, 0);
        int oppPoison = gameData.playerPoisonCounters.getOrDefault(opponentId, 0);

        // Game-over detection
        if (oppLife <= 0 || oppPoison >= 10) return GAME_OVER_SCORE;
        if (aiLife <= 0 || aiPoison >= 10) return -GAME_OVER_SCORE;

        double score = 0.0;

        // Life differential
        score += (aiLife - oppLife) * LIFE_WEIGHT;

        // Low-life bonus/penalty
        if (oppLife <= 5) score += LOW_LIFE_BONUS;
        if (aiLife <= 5) score -= LOW_LIFE_BONUS;

        // Poison counter pressure
        if (oppPoison >= 7) score += LOW_LIFE_BONUS;
        if (aiPoison >= 7) score -= LOW_LIFE_BONUS;
        score += (oppPoison - aiPoison) * LIFE_WEIGHT;

        // Card advantage
        int aiHandSize = gameData.playerHands.getOrDefault(aiPlayerId, List.of()).size();
        int oppHandSize = gameData.playerHands.getOrDefault(opponentId, List.of()).size();
        score += (aiHandSize - oppHandSize) * CARD_ADVANTAGE_WEIGHT;

        // Battlefield evaluation
        List<Permanent> aiBattlefield = gameData.playerBattlefields.getOrDefault(aiPlayerId, List.of());
        List<Permanent> oppBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());

        double aiCreatureQuality = 0;
        double oppCreatureQuality = 0;
        int aiManaSourceCount = 0;
        int oppManaSourceCount = 0;
        double aiNonCreatureValue = 0;
        double oppNonCreatureValue = 0;

        for (Permanent perm : aiBattlefield) {
            if (gameQueryService.isCreature(gameData, perm)) {
                aiCreatureQuality += creatureScore(
                        gameData, perm, aiPlayerId, opponentId, countMarkedDamage);
            }
            if (isManaSource(perm)) {
                aiManaSourceCount++;
            }
            if (perm.getCard().hasType(CardType.ENCHANTMENT) || perm.getCard().hasType(CardType.ARTIFACT)) {
                if (!gameQueryService.isCreature(gameData, perm)) {
                    aiNonCreatureValue += gameQueryService.getPermanentManaValue(gameData, perm) * 3.0;
                }
            }
        }

        for (Permanent perm : oppBattlefield) {
            if (gameQueryService.isCreature(gameData, perm)) {
                oppCreatureQuality += creatureScore(
                        gameData, perm, opponentId, aiPlayerId, countMarkedDamage);
            }
            if (isManaSource(perm)) {
                oppManaSourceCount++;
            }
            if (perm.getCard().hasType(CardType.ENCHANTMENT) || perm.getCard().hasType(CardType.ARTIFACT)) {
                if (!gameQueryService.isCreature(gameData, perm)) {
                    oppNonCreatureValue += gameQueryService.getPermanentManaValue(gameData, perm) * 3.0;
                }
            }
        }

        score += (aiCreatureQuality - oppCreatureQuality) * CREATURE_WEIGHT;
        score += manaTempoScore(aiManaSourceCount, oppManaSourceCount);
        score += (aiNonCreatureValue - oppNonCreatureValue) * NON_CREATURE_PERMANENT_WEIGHT;

        return score;
    }

    /**
     * Scores a creature permanent based on its effective stats, keywords, and current state.
     * Accounts for marked damage, summoning sickness, and tapped status.
     */
    public double creatureScore(GameData gameData, Permanent perm, UUID controllerId, UUID opponentId) {
        return creatureScore(gameData, perm, controllerId, opponentId, true);
    }

    private double creatureScore(GameData gameData, Permanent perm, UUID controllerId,
                                 UUID opponentId, boolean countMarkedDamage) {
        int power = gameQueryService.getEffectivePower(gameData, perm);
        int toughness = gameQueryService.getEffectiveToughness(gameData, perm);

        // A 4/4 with 3 damage on it is barely a 4/1 — use remaining toughness for scoring
        int effectiveToughness = Math.max(
                0, toughness - (countMarkedDamage ? perm.getMarkedDamage() : 0));

        double score = power * 3.0 + effectiveToughness * 1.5;
        score += keywordBonus(gameData, perm, controllerId, opponentId);

        // Summoning-sick creatures can't attack yet (unless they have haste)
        if (perm.isSummoningSick() && !gameQueryService.hasKeyword(gameData, perm, Keyword.HASTE)) {
            score -= 2.0;
        }

        // Tapped creatures can't block — discount their defensive value
        if (perm.isTapped()) {
            score -= 1.5;
        }

        return score;
    }

    /**
     * Returns the sacrifice cost of the cheapest creature to sacrifice from the given list.
     * Classifies creatures as "expendable" (tokens, pacified, dying, 0-power) vs "valuable"
     * (lords, real threats) and scores accordingly. Expendable creatures get near-zero cost;
     * valuable creatures get their full score plus lord bonus.
     */
    public double bestSacrificeCost(GameData gameData, List<Permanent> creatures,
                                     UUID controllerId, UUID opponentId) {
        return creatures.stream()
                .mapToDouble(p -> sacrificeCost(gameData, p, controllerId, opponentId))
                .min()
                .orElse(0);
    }

    /**
     * Computes the cost of sacrificing a specific creature.
     * Dying / stack-doomed creatures are near-free. Tokens, pacified creatures, and 0-power
     * creatures are cheap. Lords get extra cost reflecting the buff they provide to allies.
     */
    double sacrificeCost(GameData gameData, Permanent perm, UUID controllerId, UUID opponentId) {
        double baseScore = creatureScore(gameData, perm, controllerId, opponentId);

        // Creature about to die from marked damage — essentially free to sacrifice
        int effectiveToughness = gameQueryService.getEffectiveToughness(gameData, perm)
                - perm.getMarkedDamage();
        if (effectiveToughness <= 0) {
            return 0.5;
        }

        // Creature about to die from a board wipe / removal on the stack — free fodder
        // (e.g. sac to Viscera Seer for Scry before Wrath of God resolves)
        if (isDoomedByStack(gameData, perm, controllerId)) {
            return 0.5;
        }

        // Token creatures — expendable sacrifice fodder
        if (perm.getCard().isToken()) {
            return baseScore * 0.15;
        }

        // Pacified creatures (can't attack and/or block due to aura) — great sacrifice targets
        if (gameQueryService.hasAuraWithEffect(gameData, perm, EnchantedCreatureCantAttackOrBlockEffect.class)) {
            return baseScore * 0.15;
        }

        // 0-power creatures — minimal offensive value, cheap to sacrifice
        int power = gameQueryService.getEffectivePower(gameData, perm);
        if (power <= 0) {
            return baseScore * 0.3;
        }

        // Valuable: lord pumping allies — sacrifice cost includes the buff they provide
        return baseScore + lordBonus(gameData, perm, controllerId);
    }

    /**
     * True when a spell/ability already on the stack will remove this permanent if it resolves —
     * board wipes matching the permanent, lethal mass damage, or targeted destroy/exile.
     * Indestructible permanents are not doomed by destroy or lethal damage.
     */
    boolean isDoomedByStack(GameData gameData, Permanent perm, UUID controllerId) {
        if (gameData.stack == null || gameData.stack.isEmpty()) {
            return false;
        }
        for (StackEntry entry : gameData.stack) {
            for (CardEffect effect : stackEffects(entry)) {
                if (effectWouldDoomPermanent(gameData, entry, effect, perm, controllerId)) {
                    return true;
                }
            }
        }
        return false;
    }

    private List<CardEffect> stackEffects(StackEntry entry) {
        List<CardEffect> resolving = entry.getEffectsToResolve();
        if (resolving != null && !resolving.isEmpty()) {
            return resolving;
        }
        if (entry.getCard() != null) {
            return entry.getCard().getCastingCostsAndSpellEffects();
        }
        return List.of();
    }

    private boolean effectWouldDoomPermanent(GameData gameData, StackEntry entry, CardEffect effect,
                                             Permanent perm, UUID controllerId) {
        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceControllerId(entry.getControllerId());

        if (effect instanceof DestroyAllPermanentsEffect wipe) {
            if (gameQueryService.hasKeyword(gameData, perm, Keyword.INDESTRUCTIBLE)) {
                return false;
            }
            return wipe.filter() == null
                    || predicateEvaluationService.matchesPermanentPredicate(perm, wipe.filter(), filterContext);
        }
        // "Destroy all creatures [target player controls]": the target player's permanents only.
        if (effect instanceof DestroyTargetPermanentEffect wipe && wipe.sweepsBoard()) {
            if (wipe.subject().declaresPlayerTarget() && !controllerId.equals(entry.getTargetId())) {
                return false;
            }
            if (gameQueryService.hasKeyword(gameData, perm, Keyword.INDESTRUCTIBLE)) {
                return false;
            }
            return predicateEvaluationService.matchesPermanentPredicate(perm, wipe.setFilter(), filterContext);
        }

        if (effect instanceof DealDamageEffect aoe && aoe.sweepsBoard()
                && aoe.subject() instanceof PermanentSubject.ControlledBy set) {
            if (gameQueryService.hasKeyword(gameData, perm, Keyword.INDESTRUCTIBLE)) {
                return false;
            }
            if (!predicateEvaluationService.matchesPermanentPredicate(perm, set.filter(), filterContext)) {
                return false;
            }
            int damage = amountEvaluationService.evaluate(gameData, aoe.damage(),
                    AmountContext.forStackEntry(entry, null));
            int remaining = gameQueryService.getEffectiveToughness(gameData, perm) - perm.getMarkedDamage();
            return damage >= remaining;
        }

        if (AiUtils.unconditional(effect) instanceof RemovalEffect removal && removal.removalKind() != null
                && targetsPermanent(entry, perm.getId())) {
            if (removal.removalKind() == RemovalKind.DESTROY
                    && gameQueryService.hasKeyword(gameData, perm, Keyword.INDESTRUCTIBLE)) {
                return false;
            }
            return removal.removalKind() == RemovalKind.DESTROY
                    || removal.removalKind() == RemovalKind.EXILE;
        }

        return false;
    }

    private static boolean targetsPermanent(StackEntry entry, UUID permanentId) {
        if (permanentId.equals(entry.getTargetId())) {
            return true;
        }
        List<UUID> ids = entry.getTargetIds();
        return ids != null && ids.contains(permanentId);
    }

    /**
     * Scores a creature for removal targeting, considering contextual threat beyond raw stats.
     * A 2/2 lord pumping four creatures is far more dangerous than a vanilla 4/4.
     */
    public double creatureThreatScore(GameData gameData, Permanent perm, UUID controllerId, UUID opponentId) {
        double score = creatureScore(gameData, perm, controllerId, opponentId);
        score += evasionContextBonus(gameData, perm, opponentId);
        if (perm.isFaceDown()) {
            // A face-down permanent has none of its card's abilities (CR 708.2), and an opponent can't see them.
            return score;
        }
        score += lordBonus(gameData, perm, controllerId);
        score += activatedAbilityThreat(gameData, perm, controllerId);
        score += growthThreatBonus(perm);
        return score;
    }

    /**
     * Calculates the bonus value of a permanent that acts as a lord/anthem source.
     * Scores each allied creature a static boost reaches at the boost it gives that creature now
     * ({@link StaticBoostReading}, the weights of creatureScore), and each keyword grant per creature.
     */
    private double lordBonus(GameData gameData, Permanent perm, UUID controllerId) {
        double bonus = 0;
        List<Permanent> controllerBattlefield = gameData.playerBattlefields.getOrDefault(controllerId, List.of());

        for (CardEffect effect : perm.getCard().getStaticEffects()) {
            StaticBoostReading nominal = StaticBoostReading.of(amountEvaluationService, gameData, effect, perm,
                    controllerId);
            if (nominal != null) {
                if (!GrantSubjectShapes.namesAnthemSet(nominal.subject())) {
                    continue;
                }
                for (Permanent buffed : buffedCreatures(gameData, perm, controllerId, controllerBattlefield,
                        nominal.filter(), nominal.subject())) {
                    bonus += StaticBoostReading.of(amountEvaluationService, gameData, effect, perm, controllerId,
                            buffed).perCreatureValue();
                }
            } else if (effect instanceof KeywordGrantingEffect grant) {
                PermanentSubject subject = grant.subject();
                if (!GrantSubjectShapes.namesAnthemSet(subject)) {
                    continue;
                }
                int buffedCount = buffedCreatures(gameData, perm, controllerId, controllerBattlefield,
                        grant.filter(), subject).size();
                double perCreatureValue = grant.keywords().size() * 3.0;
                bonus += buffedCount * perCreatureValue;
            }
        }
        return bonus;
    }

    /**
     * The controller's creatures the static ability's set names (the engine's static membership check, so an "other
     * creatures" set leaves out the source) and its own filter matches.
     */
    private List<Permanent> buffedCreatures(GameData gameData, Permanent source, UUID controllerId,
                                            List<Permanent> battlefield,
                                            com.github.laxika.magicalvibes.model.filter.PermanentPredicate filter,
                                            PermanentSubject subject) {
        List<Permanent> buffed = new ArrayList<>();
        FilterContext ctx = FilterContext.of(gameData);
        for (Permanent p : battlefield) {
            if (!gameQueryService.staticSubjectNames(gameData, source, controllerId, controllerId, p, subject)) continue;
            if (filter != null && !predicateEvaluationService.matchesPermanentPredicate(p, filter, ctx)) continue;
            buffed.add(p);
        }
        return buffed;
    }

    /**
     * Bonus for creatures with dangerous activated abilities (damage, removal, card draw).
     */
    private double activatedAbilityThreat(GameData gameData, Permanent perm, UUID controllerId) {
        double bonus = 0;
        for (ActivatedAbility ability : perm.getCard().getActivatedAbilities(Zone.BATTLEFIELD)) {
            for (CardEffect effect : AiUtils.withDrawsDelayedFromOwnLibrary(
                    AiUtils.withEffectsDelayedAboutTheTarget(ability.getEffects()))) {
                if (effect instanceof CostEffect) continue;
                if (effect instanceof DamageDealingEffect dmg && dmg.canDamageCreatures()) {
                    bonus += amountEvaluationService.evaluate(gameData, dmg.damageAmount(),
                            new AmountContext(controllerId, perm, null, 0, 0)) * 2.0;
                } else if (AiUtils.unconditional(effect) instanceof RemovalEffect rem && rem.removalKind() == RemovalKind.EXILE) {
                    bonus += 9.0;
                } else if (AiUtils.unconditional(effect) instanceof RemovalEffect rem && rem.removalKind() == RemovalKind.DESTROY) {
                    bonus += 8.0;
                } else if (AiUtils.drawOf(effect) instanceof CardDrawingEffect draw
                        && AiUtils.drawsForController(draw)) {
                    int drawAmount = amountEvaluationService.evaluate(gameData, draw.drawnCardAmount(),
                            new AmountContext(controllerId, perm, null, 0, 0));
                    bonus += drawAmount * 4.0;
                }
            }
        }
        return bonus;
    }

    /**
     * Extra bonus for evasive creatures when the opponent cannot block them.
     * Covers all evasion types: cant-be-blocked, flying, fear, intimidate,
     * menace (≤1 blocker), and landwalk.
     */
    private double evasionContextBonus(GameData gameData, Permanent perm, UUID opponentId) {
        if (opponentId == null) return 0;

        List<Permanent> opponentBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());
        List<Permanent> opponentCreatures = opponentBattlefield.stream()
                .filter(p -> gameQueryService.isCreature(gameData, p))
                .toList();

        // Unconditional cant-be-blocked is the strongest form of evasion
        if (gameQueryService.hasCantBeBlocked(gameData, perm)) {
            return 8.0;
        }

        double bonus = 0;

        if (gameQueryService.hasKeyword(gameData, perm, Keyword.FLYING)) {
            boolean opponentCanBlockFlyers = opponentCreatures.stream()
                    .anyMatch(p -> gameQueryService.hasKeyword(gameData, p, Keyword.FLYING)
                            || gameQueryService.hasKeyword(gameData, p, Keyword.REACH));
            if (!opponentCanBlockFlyers) {
                bonus += 6.0;
            }
        }

        if (gameQueryService.hasKeyword(gameData, perm, Keyword.FEAR)) {
            boolean opponentCanBlockFear = opponentCreatures.stream()
                    .anyMatch(p -> gameQueryService.isArtifact(gameData, p)
                            || gameQueryService.getEffectiveColor(gameData, p) == CardColor.BLACK);
            if (!opponentCanBlockFear) {
                bonus += 6.0;
            }
        }

        if (gameQueryService.hasKeyword(gameData, perm, Keyword.INTIMIDATE)) {
            CardColor attackerColor = gameQueryService.getEffectiveColor(gameData, perm);
            boolean opponentCanBlockIntimidate = opponentCreatures.stream()
                    .anyMatch(p -> gameQueryService.isArtifact(gameData, p)
                            || gameQueryService.getEffectiveColor(gameData, p) == attackerColor);
            if (!opponentCanBlockIntimidate) {
                bonus += 6.0;
            }
        }

        if (gameQueryService.hasKeyword(gameData, perm, Keyword.MENACE)) {
            // Menace requires 2 blockers — if opponent has ≤1 creature, it's effectively unblockable
            if (opponentCreatures.size() <= 1) {
                bonus += 6.0;
            }
        }

        // Landwalk: unblockable if opponent has matching land type
        for (var entry : Keyword.LANDWALK_MAP.entrySet()) {
            if (gameQueryService.hasKeyword(gameData, perm, entry.getKey())
                    && opponentBattlefield.stream()
                            .anyMatch(p -> p.getCard().getSubtypes().contains(entry.getValue()))) {
                bonus += 6.0;
                break; // One landwalk is enough for the evasion bonus
            }
        }

        return bonus;
    }

    /**
     * Bonus for slith-type creatures that grow when they deal combat damage to a player.
     */
    private double growthThreatBonus(Permanent perm) {
        double bonus = 0;
        for (CardEffect effect : WatchedAbilities.rawEffects(
                WatchedAbilities.printed(perm.getCard(), Triggers.dealsCombatDamageToPlayer(), Zone.BATTLEFIELD))) {
            if (effect instanceof PutCountersEffect counters
                    && counters.subject() instanceof PermanentSubject.Source
                    && counters.amount() instanceof Fixed fixed) {
                int sign = switch (counters.counterType()) {
                    case PLUS_ONE_PLUS_ONE -> 1;
                    case MINUS_ONE_MINUS_ONE -> -1;
                    default -> 0;
                };
                bonus += fixed.value() * sign * 2 * 3.0;
            }
        }
        return bonus;
    }

    /**
     * Scores a creature card (not yet on the battlefield) based on its base stats and keywords.
     * Context-aware version: scales lifelink value by the AI's danger level.
     */
    public double creatureCardScore(GameData gameData, Card card, UUID aiPlayerId) {
        int power = card.getPower() != null ? card.getPower() : 0;
        int toughness = card.getToughness() != null ? card.getToughness() : 0;

        double score = power * 3.0 + toughness * 1.5;

        UUID opponentId = getOpponentId(gameData, aiPlayerId);
        int oppBoardDamage = computeOpponentBoardDamage(gameData, opponentId);
        int aiLife = gameData.getLife(aiPlayerId);
        double lgMultiplier = lifeGainMultiplier(oppBoardDamage, aiLife);

        Set<Keyword> keywords = card.getKeywords();
        if (keywords.contains(Keyword.FLYING)) score += 4;
        if (keywords.contains(Keyword.FIRST_STRIKE)) score += 3;
        if (keywords.contains(Keyword.DOUBLE_STRIKE)) score += 6;
        if (keywords.contains(Keyword.TRAMPLE)) score += 2;
        if (keywords.contains(Keyword.VIGILANCE)) score += 2;
        if (keywords.contains(Keyword.LIFELINK)) score += 3 * lgMultiplier;
        if (keywords.contains(Keyword.INDESTRUCTIBLE)) score += 5;
        if (keywords.contains(Keyword.MENACE)) score += 2;
        if (keywords.contains(Keyword.HEXPROOF)) score += 3;
        if (keywords.contains(Keyword.SHROUD)) score += 3;
        if (keywords.contains(Keyword.FEAR)) score += 2;
        if (keywords.contains(Keyword.INTIMIDATE)) score += 2;
        if (keywords.contains(Keyword.DEFENDER)) score -= 3;
        if (keywords.contains(Keyword.HASTE)) score += 1;
        if (keywords.contains(Keyword.INFECT)) score += 4;

        return score;
    }

    private double keywordBonus(GameData gameData, Permanent perm, UUID controllerId, UUID opponentId) {
        double bonus = 0;

        // Unconditional cant-be-blocked: highly valuable
        if (gameQueryService.hasCantBeBlocked(gameData, perm)) {
            bonus += 8;
        }

        // Flying is worth more when opponent has no flyers or reach (effectively unblockable)
        if (gameQueryService.hasKeyword(gameData, perm, Keyword.FLYING)) {
            if (opponentId != null) {
                boolean opponentCanBlockFlyers = gameData.playerBattlefields.getOrDefault(opponentId, List.of()).stream()
                        .filter(p -> gameQueryService.isCreature(gameData, p))
                        .anyMatch(p -> gameQueryService.hasKeyword(gameData, p, Keyword.FLYING)
                                || gameQueryService.hasKeyword(gameData, p, Keyword.REACH));
                bonus += opponentCanBlockFlyers ? 4 : 8;
            } else {
                bonus += 4;
            }
        }
        if (gameQueryService.hasKeyword(gameData, perm, Keyword.FIRST_STRIKE)) bonus += 3;
        if (gameQueryService.hasKeyword(gameData, perm, Keyword.DOUBLE_STRIKE)) bonus += 6;
        if (gameQueryService.hasKeyword(gameData, perm, Keyword.TRAMPLE)) bonus += 2;
        if (gameQueryService.hasKeyword(gameData, perm, Keyword.VIGILANCE)) bonus += 2;
        if (gameQueryService.hasKeyword(gameData, perm, Keyword.LIFELINK)) {
            int oppBoardDamage = computeOpponentBoardDamage(gameData, opponentId);
            int controllerLife = gameData.getLife(controllerId);
            bonus += 3 * lifeGainMultiplier(oppBoardDamage, controllerLife);
        }
        if (gameQueryService.hasKeyword(gameData, perm, Keyword.INDESTRUCTIBLE)) bonus += 5;

        // Menace: worth more when opponent has ≤1 creature (effectively unblockable)
        if (gameQueryService.hasKeyword(gameData, perm, Keyword.MENACE)) {
            if (opponentId != null) {
                long opponentCreatureCount = gameData.playerBattlefields.getOrDefault(opponentId, List.of()).stream()
                        .filter(p -> gameQueryService.isCreature(gameData, p))
                        .count();
                bonus += opponentCreatureCount <= 1 ? 6 : 2;
            } else {
                bonus += 2;
            }
        }

        if (gameQueryService.hasKeyword(gameData, perm, Keyword.HEXPROOF)) bonus += 3;
        if (gameQueryService.hasKeyword(gameData, perm, Keyword.SHROUD)) bonus += 3;

        // Fear: worth more when opponent has no black creatures or artifacts
        if (gameQueryService.hasKeyword(gameData, perm, Keyword.FEAR)) {
            if (opponentId != null) {
                boolean opponentCanBlockFear = gameData.playerBattlefields.getOrDefault(opponentId, List.of()).stream()
                        .filter(p -> gameQueryService.isCreature(gameData, p))
                        .anyMatch(p -> gameQueryService.isArtifact(gameData, p)
                                || gameQueryService.getEffectiveColor(gameData, p) == CardColor.BLACK);
                bonus += opponentCanBlockFear ? 2 : 8;
            } else {
                bonus += 2;
            }
        }

        // Intimidate: worth more when opponent has no same-color creatures or artifacts
        if (gameQueryService.hasKeyword(gameData, perm, Keyword.INTIMIDATE)) {
            if (opponentId != null) {
                CardColor attackerColor = gameQueryService.getEffectiveColor(gameData, perm);
                boolean opponentCanBlockIntimidate = gameData.playerBattlefields.getOrDefault(opponentId, List.of()).stream()
                        .filter(p -> gameQueryService.isCreature(gameData, p))
                        .anyMatch(p -> gameQueryService.isArtifact(gameData, p)
                                || gameQueryService.getEffectiveColor(gameData, p) == attackerColor);
                bonus += opponentCanBlockIntimidate ? 2 : 8;
            } else {
                bonus += 2;
            }
        }

        if (gameQueryService.hasKeyword(gameData, perm, Keyword.DEFENDER)) bonus -= 3;
        if (gameQueryService.hasKeyword(gameData, perm, Keyword.HASTE)) bonus += 1;
        if (gameQueryService.hasKeyword(gameData, perm, Keyword.INFECT)) bonus += 4;

        // Landwalk bonuses: effectively unblockable if opponent has matching land type
        if (opponentId != null) {
            List<Permanent> oppBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());
            for (var entry : Keyword.LANDWALK_MAP.entrySet()) {
                if (gameQueryService.hasKeyword(gameData, perm, entry.getKey())
                        && oppBattlefield.stream().anyMatch(p -> p.getCard().getSubtypes().contains(entry.getValue()))) {
                    bonus += 6;
                }
            }
        }

        return bonus;
    }

    /**
     * Computes the total power of non-defender creatures an opponent controls.
     */
    int computeOpponentBoardDamage(GameData gameData, UUID opponentId) {
        List<Permanent> oppBattlefield = gameData.playerBattlefields.getOrDefault(opponentId, List.of());
        int damage = 0;
        for (Permanent perm : oppBattlefield) {
            if (!gameQueryService.isCreature(gameData, perm)) continue;
            if (gameQueryService.hasKeyword(gameData, perm, Keyword.DEFENDER)) continue;
            int power = gameQueryService.getEffectivePower(gameData, perm);
            if (power > 0) damage += power;
        }
        return damage;
    }

    /**
     * Returns a multiplier (0.3–3.0) that scales life gain/loss value by the controller's
     * danger level. At 20 life with 5 opponent damage, multiplier ≈ 0.3 (life gain is cheap).
     * At 5 life with 8 damage incoming, multiplier ≈ 1.6 (life gain is very valuable).
     */
    static double lifeGainMultiplier(int opponentBoardDamage, int controllerLife) {
        if (controllerLife <= 0 || opponentBoardDamage <= 0) return 0.3;
        return Math.max(0.3, Math.min(3.0, (double) opponentBoardDamage / controllerLife));
    }

    /**
     * Returns true if the permanent is a mana source: lands or non-land permanents
     * with mana-producing tap abilities (e.g. mana dorks, mana rocks).
     */
    private boolean isManaSource(Permanent perm) {
        if (perm.getCard().hasType(CardType.LAND)) {
            return true;
        }
        return PotentialManaService.hasFreeTapManaAbility(perm.getCard());
    }

    /**
     * Computes the tempo score from the mana source differential using diminishing returns.
     * Each additional mana source is worth less than the previous one, modeling the fact
     * that the difference between 3 and 5 mana is far more impactful than 8 and 10.
     * Uses sqrt scaling: score = MANA_TEMPO_WEIGHT * (sqrt(aiCount) - sqrt(oppCount)).
     */
    static double manaTempoScore(int aiManaSourceCount, int oppManaSourceCount) {
        return MANA_TEMPO_WEIGHT * (Math.sqrt(aiManaSourceCount) - Math.sqrt(oppManaSourceCount));
    }

    private UUID getOpponentId(GameData gameData, UUID playerId) {
        for (UUID id : gameData.orderedPlayerIds) {
            if (!id.equals(playerId)) {
                return id;
            }
        }
        return null;
    }
}
