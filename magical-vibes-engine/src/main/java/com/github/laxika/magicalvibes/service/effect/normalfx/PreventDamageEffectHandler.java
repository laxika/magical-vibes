package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.DamagePreventionLifeGainShield;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link PreventDamageEffect}: writes the shield-state slot selected by the effect's
 * {@code PreventionScope}. Each branch is the verbatim body of the pre-collapse per-record handler;
 * the consumption side lives unchanged in {@code DamagePreventionService}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PreventDamageEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final PlayerInputService playerInputService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PreventDamageEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (PreventDamageEffect) effect;
        switch (e.scope()) {
            case NEXT_TO_ANY -> nextToTarget(gameData, entry, e);
            case NEXT_TO_CONTROLLER -> nextToController(gameData, entry, e);
            case NEXT_TO_SELF -> nextToSelf(gameData, entry, e);
            case NEXT_TO_ENCHANTED -> nextToEnchanted(gameData, entry, e);
            case NEXT_TO_TARGET, NEXT_TO_TARGET_CREATURE, NEXT_TO_TARGET_PLAYER_OR_PLANESWALKER ->
                    nextToTarget(gameData, entry, e);
            case NEXT_TO_TARGET_AND_SHARING_CREATURES -> nextToTargetAndSharingCreatures(gameData, entry, e);
            case NEXT_TO_EACH_CREATURE_AND_PLAYER -> nextToEachCreatureAndPlayer(gameData, entry, e);
            case NEXT_TO_CONTROLLED_CREATURES -> nextToControlledCreatures(gameData, entry, e);
            case ALL_COMBAT -> {
                addPrevention(gameData, entry, e, null, Duration.UNTIL_END_OF_TURN);
                gameLogService.append(gameData, GameLog.text("All combat damage will be prevented this turn."));
            }
            case ALL_COMBAT_BY_ATTACKING_CREATURES -> {
                addPrevention(gameData, entry, e, null, Duration.UNTIL_END_OF_TURN);
                gameLogService.append(gameData,
                        GameLog.text("All combat damage dealt by attacking creatures will be prevented this turn."));
            }
            case ALL_COMBAT_TO_PLAYERS -> {
                addPrevention(gameData, entry, e, null, Duration.UNTIL_END_OF_TURN);
                gameLogService.append(gameData, GameLog.text("All combat damage that would be dealt to players will be prevented this turn."));
            }
            case ALL_COMBAT_TO_CONTROLLER_AND_PLANESWALKERS -> {
                UUID controllerId = entry.getControllerId();
                if (controllerId != null) {
                    addPrevention(gameData, entry, e, controllerId, Duration.UNTIL_END_OF_TURN);
                }
                String playerName = gameData.playerIdToName.get(controllerId);
                gameLogService.append(gameData, GameLog.text(
                        "All combat damage that would be dealt to " + playerName
                                + " and planeswalkers " + playerName + " controls this turn is prevented."));
            }
            case ALL_TO_CREATURES -> {
                addPrevention(gameData, entry, e, null, Duration.UNTIL_END_OF_TURN);
                gameLogService.append(gameData, GameLog.text("All damage that would be dealt to creatures this turn is prevented."));
            }
            case ALL_TO_CONTROLLED_CREATURES -> {
                UUID controllerId = entry.getControllerId();
                if (controllerId != null) {
                    addPrevention(gameData, entry, e, controllerId, Duration.UNTIL_END_OF_TURN);
                }
                gameLogService.append(gameData, GameLog.text(
                        "All damage that would be dealt this turn to creatures controlled by the spell's controller is prevented."));
            }
            case ALL_BY_CREATURES -> {
                addPrevention(gameData, entry, e, null, Duration.UNTIL_END_OF_TURN);
                gameLogService.append(gameData, GameLog.text("All damage that would be dealt by creatures this turn is prevented."));
            }
            case ALL_BY_OPPONENT_CREATURES -> {
                UUID controllerId = entry.getControllerId();
                if (controllerId != null) {
                    addPrevention(gameData, entry, e, controllerId, Duration.UNTIL_END_OF_TURN);
                }
                gameLogService.append(gameData, GameLog.text(
                        "All damage that would be dealt this turn by creatures controlled by the spell's controller's opponents is prevented."));
            }
            case ALL_COMBAT_BY_TARGET_OPPONENT_CREATURES -> {
                UUID targetId = entry.getTargetId();
                if (targetId != null && gameData.playerIds.contains(targetId)) {
                    addPrevention(gameData, entry, e, targetId, Duration.UNTIL_END_OF_TURN);
                }
                gameLogService.append(gameData, GameLog.text(
                        "All combat damage that would be dealt this turn by creatures controlled by the targeted opponent is prevented."));
            }
            case ALL_TO_MATCHING_PERMANENTS -> {
                addPrevention(gameData, entry, e, null, Duration.UNTIL_END_OF_TURN);
                gameLogService.append(gameData, GameLog.text("All damage that would be dealt to the affected permanents this turn is prevented."));
            }
            case ALL_TO_CONTROLLED_MATCHING_PERMANENTS -> {
                UUID controllerId = entry.getControllerId();
                if (controllerId != null) {
                    addPrevention(gameData, entry, e, controllerId, Duration.UNTIL_END_OF_TURN);
                }
                gameLogService.append(gameData, GameLog.text(
                        "All damage that would be dealt this turn to matching permanents you control is prevented."));
            }
            case ALL_TO_CONTROLLED_MATCHING_PERMANENTS_AT_RESOLUTION -> {
                UUID controllerId = entry.getControllerId();
                List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
                if (battlefield != null) {
                    FilterContext context = FilterContext.of(gameData).withSourceControllerId(controllerId);
                    for (Permanent permanent : List.copyOf(battlefield)) {
                        if (predicateEvaluationService.matchesPermanentPredicate(
                                permanent, e.victimPredicate(), context)) {
                            addPreventionOnPermanent(gameData, entry, e, permanent.getId(), Duration.UNTIL_END_OF_TURN);
                        }
                    }
                }
                gameLogService.append(gameData, GameLog.text(
                        "All damage that would be dealt this turn to those permanents is prevented."));
            }
            case ALL_COMBAT_TO_CONTROLLED_MATCHING_PERMANENTS -> {
                UUID controllerId = entry.getControllerId();
                if (controllerId != null) {
                    addPrevention(gameData, entry, e, controllerId, Duration.UNTIL_END_OF_TURN);
                }
                gameLogService.append(gameData, GameLog.text(
                        "All combat damage that would be dealt this turn to matching permanents you control is prevented."));
            }
            case ALL_TO_TARGET_CREATURES -> allToTargetCreatures(gameData, entry, e);
            case ALL_TO_TARGET_CREATURES_AND_ADD_PLUS_ONE_PLUS_ONE_COUNTERS,
                 ALL_TO_TARGET_CREATURES_REPLACED_BY_PLUS_ONE_PLUS_ONE_COUNTERS ->
                    allToTargetCreaturesAndAddPlusOnePlusOneCounters(gameData, entry, e);
            case ALL_BY_TARGET_CREATURES -> allByTargetCreatures(gameData, entry, e);
            case ALL_BY_PERMANENTS -> allByPermanents(gameData, entry, e);
            case ALL_BY_TARGET_CREATURES_WHILE_SOURCE_REMAINS ->
                    allByTargetCreatureWhileSourceRemains(gameData, entry, e);
            case ALL_BY_TARGET_PERMANENT_UNTIL_NEXT_TURN -> allByTargetPermanentUntilNextTurn(gameData, entry, e);
            case ALL_TO_AND_BY_TARGET_PERMANENT_UNTIL_NEXT_TURN ->
                    allToAndByTargetPermanentUntilNextTurn(gameData, entry, e);
            case ALL_TO_SELF -> allToSelf(gameData, entry, e);
            case ALL_BY_SELF -> allBySelf(gameData, entry, e);
            case ALL_TO_CONTROLLER_AND_PERMANENTS -> {
                UUID controllerId = entry.getControllerId();
                addPrevention(gameData, entry, e, controllerId, Duration.UNTIL_END_OF_TURN);
                String playerName = gameData.playerIdToName.get(controllerId);
                gameLogService.append(gameData, GameLog.text(
                        "All damage that would be dealt to " + playerName + " and permanents " + playerName + " controls this turn is prevented."));
            }
            case ALL_TO_CONTROLLER_AND_CREATURES -> {
                UUID controllerId = entry.getControllerId();
                addPrevention(gameData, entry, e, controllerId, Duration.UNTIL_END_OF_TURN);
                String playerName = gameData.playerIdToName.get(controllerId);
                gameLogService.append(gameData, GameLog.text(
                        "All damage that would be dealt to " + playerName + " and creatures " + playerName + " controls this turn is prevented."));
            }
            case ALL_TO_CONTROLLER_AND_CREATURES_FROM_MATCHING_SOURCES -> {
                UUID controllerId = entry.getControllerId();
                if (controllerId != null) {
                    addPrevention(gameData, entry, e, controllerId, Duration.UNTIL_END_OF_TURN);
                }
                String playerName = gameData.playerIdToName.get(controllerId);
                gameLogService.append(gameData, GameLog.text(
                        "All damage that would be dealt to " + playerName + " and creatures " + playerName
                                + " controls this turn by matching sources is prevented."));
            }
            case ALL_TO_CONTROLLER -> {
                UUID controllerId = entry.getControllerId();
                addPrevention(gameData, entry, e, controllerId, Duration.UNTIL_END_OF_TURN);
                gameLogService.append(gameData, GameLog.text("All damage that would be dealt to "
                        + gameData.playerIdToName.get(controllerId) + " this turn is prevented."));
            }
            case ALL_TO_CONTROLLER_UNTIL_NEXT_TURN -> {
                UUID controllerId = entry.getControllerId();
                addPrevention(gameData, entry, e, controllerId, Duration.UNTIL_YOUR_NEXT_TURN);
                gameLogService.append(gameData, GameLog.text("All damage that would be dealt to "
                        + gameData.playerIdToName.get(controllerId) + " until their next turn is prevented."));
            }
            case ALL_TO_CONTROLLER_FROM_ATTACKERS -> {
                UUID controllerId = entry.getControllerId();
                addPrevention(gameData, entry, e, controllerId, Duration.UNTIL_END_OF_TURN);
                String playerName = gameData.playerIdToName.get(controllerId);
                gameLogService.append(gameData, GameLog.text(
                        "All damage that would be dealt to " + playerName + " this turn by attacking creatures is prevented."));
            }
            case ALL_TO_CONTROLLER_FROM_MATCHING_SOURCES -> {
                UUID controllerId = entry.getControllerId();
                if (controllerId != null) {
                    addPrevention(gameData, entry, e, controllerId, Duration.UNTIL_END_OF_TURN);
                }
                gameLogService.append(gameData, GameLog.text(
                        "All damage that would be dealt to " + gameData.playerIdToName.get(controllerId)
                                + " this turn by matching creatures is prevented."));
            }
            case NEXT_TO_CONTROLLER_FROM_MATCHING_SOURCES -> nextToControllerFromMatchingSources(gameData, entry, e);
            case ALL_TO_PLAYERS_FROM_MATCHING_SOURCES -> {
                addPrevention(gameData, entry, e, null, Duration.UNTIL_END_OF_TURN);
                gameLogService.append(gameData, GameLog.text(
                        "All damage that would be dealt to players this turn by matching sources is prevented."));
            }
            case ALL_FROM_COLORS -> {
                addPrevention(gameData, entry, e, null, Duration.UNTIL_END_OF_TURN);
                String colorNames = e.sourceColors().stream()
                        .map(c -> c.name().toLowerCase())
                        .sorted()
                        .reduce((a, b) -> a + " and " + b)
                        .orElse("");
                gameLogService.append(gameData, GameLog.text(
                        "All damage from " + colorNames + " sources will be prevented this turn."));
            }
            case ALL_FROM_COLORS_TO_CONTROLLED_CREATURES -> allFromColorsToControlledCreatures(gameData, entry, e);
            case ALL_FROM_CHOSEN_COLOR -> allFromChosenColor(gameData, entry);
            case ALL_FROM_NON_HUMAN_SOURCES -> {
                addPrevention(gameData, entry, e, null, Duration.UNTIL_END_OF_TURN);
                gameLogService.append(gameData, GameLog.text(
                        "All damage from non-Human sources will be prevented this turn."));
            }
            case ALL_COMBAT_EXCEPT -> {
                var exemptPredicate = e.exemptPredicate();
                if (exemptPredicate instanceof PermanentIsSourcePermanentPredicate
                        && entry.getSourcePermanentId() != null) {
                    exemptPredicate = new PermanentIsSpecificPermanentPredicate(entry.getSourcePermanentId());
                }
                addPrevention(gameData, entry,
                        PreventDamageEffect.allCombatExcept(exemptPredicate), entry.getControllerId(),
                        Duration.UNTIL_END_OF_TURN);
                gameLogService.append(gameData, GameLog.text(
                        "Combat damage from creatures that don't match the exemption will be prevented this turn."));
            }
            case ALL_COMBAT_EXCEPT_TARGET -> allCombatExceptTarget(gameData, entry);
        }
    }

    private void nextToControllerFromMatchingSources(GameData gameData, StackEntry entry, PreventDamageEffect effect) {
        UUID controllerId = entry.getControllerId();
        if (controllerId == null) {
            return;
        }

        Permanent source = entry.getSourcePermanentSnapshot();
        if (source == null && entry.getSourcePermanentId() != null) {
            source = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        }
        PermanentPredicate sourcePredicate = resolveChosenSubtypePredicate(effect.sourcePredicate(),
                source == null ? null : source.choicesFor(entry.getGainLink()).subtype());
        if (sourcePredicate == null) {
            return;
        }

        addPrevention(gameData, entry, new PreventDamageEffect(effect.scope(), effect.amount(), effect.combatOnly(),
                effect.sourceColors(), effect.exemptPredicate(), effect.victimPredicate(), effect.gainLife(),
                sourcePredicate), controllerId, Duration.UNTIL_END_OF_TURN);
        gameLogService.append(gameData, GameLog.text(
                "The next damage that would be dealt to " + gameData.playerIdToName.get(controllerId)
                        + " by a matching source is prevented."));
    }

    private PermanentPredicate resolveChosenSubtypePredicate(PermanentPredicate predicate, CardSubtype chosenSubtype) {
        if (predicate instanceof PermanentHasSourceChosenSubtypePredicate) {
            return chosenSubtype == null ? null : new PermanentHasSubtypePredicate(chosenSubtype);
        }
        if (predicate instanceof PermanentAllOfPredicate all) {
            List<PermanentPredicate> resolved = new java.util.ArrayList<>();
            for (PermanentPredicate child : all.predicates()) {
                PermanentPredicate resolvedChild = resolveChosenSubtypePredicate(child, chosenSubtype);
                if (resolvedChild == null) {
                    return null;
                }
                resolved.add(resolvedChild);
            }
            return new PermanentAllOfPredicate(resolved);
        }
        return predicate;
    }

    private void allFromColorsToControlledCreatures(GameData gameData, StackEntry entry, PreventDamageEffect effect) {
        UUID controllerId = entry.getControllerId();
        if (controllerId == null) {
            return;
        }

        addPrevention(gameData, entry, effect, controllerId, Duration.UNTIL_END_OF_TURN);

        String colorNames = effect.sourceColors().stream()
                .map(color -> color.name().toLowerCase())
                .sorted()
                .reduce((first, second) -> first + " and " + second)
                .orElse("");
        gameLogService.append(gameData, GameLog.text(
                "All damage from " + colorNames + " sources that would be dealt to creatures "
                        + gameData.playerIdToName.get(controllerId) + " controls will be prevented this turn."));
    }

    private void allFromChosenColor(GameData gameData, StackEntry entry) {
        if (gameData.chosenSpellColor == null) {
            gameData.rerunCurrentEffectAfterInteraction = true;
            playerInputService.beginSpellColorChoice(gameData, entry.getControllerId());
            return;
        }

        CardColor chosenColor = gameData.chosenSpellColor;
        gameData.chosenSpellColor = null;
        gameData.rerunCurrentEffectAfterInteraction = false;
        addPrevention(gameData, entry, PreventDamageEffect.fromColors(Set.of(chosenColor)), null,
                Duration.UNTIL_END_OF_TURN);
        gameLogService.append(gameData, GameLog.text(
                "All damage from " + chosenColor.name().toLowerCase()
                        + " sources will be prevented this turn."));
    }

    private void nextToController(GameData gameData, StackEntry entry, PreventDamageEffect e) {
        UUID controllerId = entry.getControllerId();
        if (controllerId == null) return;
        int amount = evaluate(gameData, entry, e);

        gameData.addPlayerDamagePreventionShield(entry.getCard().getName(), controllerId, controllerId, amount,
                e.combatOnly());

        String controllerName = gameData.playerIdToName.get(controllerId);
        String logEntry = "The next " + amount + (e.combatOnly() ? " combat damage " : " damage ")
                + "that would be dealt to " + controllerName + " is prevented.";
        gameLogService.append(gameData, GameLog.text(logEntry));
        log.info("Game {} - Prevention shield {} added to controller {}", gameData.id, amount, controllerName);
    }

    private void nextToSelf(GameData gameData, StackEntry entry, PreventDamageEffect e) {
        UUID sourceId = entry.getSourcePermanentId();
        // Without the source creature on the battlefield the ability does nothing.
        if (sourceId == null) return;

        Permanent source = gameQueryService.findPermanentById(gameData, sourceId);
        if (source == null) return;
        int amount = evaluate(gameData, entry, e);

        gameData.addPermanentDamagePreventionShield(entry.getCard().getName(), entry.getSourcePermanentId(),
                entry.getControllerId(), source.getId(), amount, false);

        gameLogService.append(gameData, GameLog.textCardText(
                "The next " + amount + " damage that would be dealt to ", source.getCard(), " this turn is prevented."));
        log.info("Game {} - Self prevention shield {} added to permanent {}", gameData.id, amount,
                source.getCard().getName());
    }

    private void nextToEnchanted(GameData gameData, StackEntry entry, PreventDamageEffect e) {
        UUID sourceId = entry.getSourcePermanentId();
        if (sourceId == null) return;

        // An Aura that has left the battlefield uses what it was last attached to (CR 608.2h).
        Permanent aura = gameQueryService.findPermanentById(gameData, sourceId);
        if (aura == null) {
            aura = entry.getSourcePermanentSnapshot();
        }
        if (aura == null || aura.getAttachedTo() == null) return;

        Permanent enchanted = gameQueryService.findPermanentById(gameData, aura.getAttachedTo());
        if (enchanted == null) return;
        int amount = evaluate(gameData, entry, e);

        gameData.addPermanentDamagePreventionShield(entry.getCard().getName(), entry.getSourcePermanentId(),
                entry.getControllerId(), enchanted.getId(), amount, false);

        gameLogService.append(gameData, GameLog.textCardText(
                "The next " + amount + " damage that would be dealt to ", enchanted.getCard(), " this turn is prevented."));
        log.info("Game {} - Enchanted prevention shield {} added to permanent {}", gameData.id, amount,
                enchanted.getCard().getName());
    }

    private void nextToEachCreatureAndPlayer(GameData gameData, StackEntry entry, PreventDamageEffect e) {
        int amount = evaluate(gameData, entry, e);

        gameData.forEachBattlefield((playerId, battlefield) -> {
            for (Permanent permanent : battlefield) {
                if (gameQueryService.isCreature(gameData, permanent)) {
                    gameData.addPermanentDamagePreventionShield(entry.getCard().getName(), entry.getSourcePermanentId(),
                entry.getControllerId(), permanent.getId(), amount, false);
                }
            }
        });

        for (UUID playerId : gameData.orderedPlayerIds) {
            gameData.addPlayerDamagePreventionShield(entry.getCard().getName(), entry.getControllerId(), playerId,
                    amount, false);
        }

        gameLogService.append(gameData, GameLog.text(
                "The next " + amount + " damage that would be dealt to each creature and each player this turn is prevented."));
        log.info("Game {} - Prevention shield {} added to every creature and player", gameData.id, amount);
    }

    private void nextToControlledCreatures(GameData gameData, StackEntry entry, PreventDamageEffect e) {
        UUID controllerId = entry.getControllerId();
        if (controllerId == null) return;

        int amount = evaluate(gameData, entry, e);
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield != null) {
            for (Permanent permanent : battlefield) {
                if (gameQueryService.isCreature(gameData, permanent)) {
                    gameData.addPermanentDamagePreventionShield(entry.getCard().getName(), entry.getSourcePermanentId(),
                entry.getControllerId(), permanent.getId(), amount, false);
                }
            }
        }

        String controllerName = gameData.playerIdToName.get(controllerId);
        gameLogService.append(gameData, GameLog.text(
                "The next " + amount + " damage that would be dealt to each creature "
                        + controllerName + " controls this turn is prevented."));
        log.info("Game {} - Prevention shield {} added to creatures controlled by {}", gameData.id, amount,
                controllerName);
    }

    private void nextToTarget(GameData gameData, StackEntry entry, PreventDamageEffect e) {
        UUID targetId = entry.getTargetId();
        if (targetId == null) {
            // An ability with several targets (Soldevi Heretic): the prevention's is its first, unless it became
            // illegal (CR 608.2b).
            List<UUID> firstGroup = entry.targetsForGroup(0);
            if (firstGroup.isEmpty()) {
                return;
            }
            targetId = firstGroup.getFirst();
        }
        int amount = evaluate(gameData, entry, e);

        if (e.gainLife()) {
            gameData.addShield(new DamagePreventionLifeGainShield(
                    targetId, entry.getControllerId(), amount));
            gameLogService.append(gameData, GameLog.text(
                    "The next " + amount + " damage that would be dealt to the target is prevented; "
                            + "the controller gains life equal to the damage prevented."));
            return;
        }

        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target != null) {
            gameData.addPermanentDamagePreventionShield(entry.getCard().getName(), entry.getSourcePermanentId(),
                entry.getControllerId(), target.getId(), amount, false);

            gameLogService.append(gameData, GameLog.textCardText(
                    "The next " + amount + " damage that would be dealt to ", target.getCard(), " is prevented."));
            log.info("Game {} - Prevention shield {} added to permanent {}", gameData.id, amount,
                    target.getCard().getName());
            return;
        }

        if (gameData.playerIds.contains(targetId)) {
            gameData.addPlayerDamagePreventionShield(entry.getCard().getName(), entry.getControllerId(), targetId,
                    amount, false);

            String playerName = gameData.playerIdToName.get(targetId);
            String logEntry = "The next " + amount + " damage that would be dealt to " + playerName + " is prevented.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - Prevention shield {} added to player {}", gameData.id, amount, playerName);
        }
    }

    private void nextToTargetAndSharingCreatures(GameData gameData, StackEntry entry, PreventDamageEffect e) {
        UUID targetId = entry.getTargetId();
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null || !gameQueryService.isCreature(gameData, target)) return;

        int amount = evaluate(gameData, entry, e);
        var targetColors = gameQueryService.getEffectiveColors(gameData, target);
        gameData.forEachBattlefield((playerId, battlefield) -> battlefield.stream()
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                .filter(permanent -> permanent.getId().equals(targetId)
                        || (!targetColors.isEmpty()
                        && gameQueryService.getEffectiveColors(gameData, permanent).stream().anyMatch(targetColors::contains)))
                .forEach(permanent -> gameData.addPermanentDamagePreventionShield(entry.getCard().getName(),
                        entry.getSourcePermanentId(), entry.getControllerId(), permanent.getId(), amount, false)));

        gameLogService.append(gameData, GameLog.text(
                "The next " + amount + " damage that would be dealt to the target creature and each creature sharing a color with it this turn is prevented."));
    }

    private void allCombatExceptTarget(GameData gameData, StackEntry entry) {
        UUID targetId = entry.getTargetId();
        if (targetId == null) return;

        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) return;

        addPrevention(gameData, entry,
                PreventDamageEffect.allCombatExcept(new PermanentIsSpecificPermanentPredicate(targetId)),
                entry.getControllerId(), Duration.UNTIL_END_OF_TURN);
        gameLogService.append(gameData, GameLog.textCardText(
                "All combat damage that would be dealt by creatures other than ", target.getCard(),
                " this turn is prevented."));
    }

    private void allToTargetCreatures(GameData gameData, StackEntry entry, PreventDamageEffect e) {
        // Multi-target: shield each valid creature in this effect's target group (e.g. Redeem's
        // "up to two target creatures"). Falls back to the single target for one-target spells/abilities.
        List<UUID> targetIds = entry.targetsForEffect(e);
        if (!targetIds.isEmpty()) {
            for (UUID targetId : targetIds) {
                shieldTarget(gameData, entry, e, targetId);
            }
            return;
        }

        shieldTarget(gameData, entry, e, entry.getTargetId());
    }

    private void allToTargetCreaturesAndAddPlusOnePlusOneCounters(
            GameData gameData, StackEntry entry, PreventDamageEffect effect) {
        List<UUID> targetIds = entry.targetsForEffect(effect);
        if (targetIds.isEmpty() && entry.getTargetId() != null) {
            targetIds = List.of(entry.getTargetId());
        }
        for (UUID targetId : targetIds) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null) {
                continue;
            }

            addPreventionOnPermanent(gameData, entry, effect, targetId, Duration.UNTIL_END_OF_TURN);
            gameLogService.append(gameData, GameLog.textCardText(
                    "All damage that would be dealt to ", target.getCard(),
                    " this turn is prevented; a +1/+1 counter is put on it for each 1 damage prevented this way."));
        }
    }

    private void shieldTarget(GameData gameData, StackEntry entry, PreventDamageEffect e, UUID targetId) {
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) {
            return;
        }

        addPreventionOnPermanent(gameData, entry, e, targetId, Duration.UNTIL_END_OF_TURN);
        if (e.combatOnly()) {
            gameLogService.append(gameData, GameLog.textCardText(
                    "All combat damage that would be dealt to ", target.getCard(), " this turn is prevented."));
        } else {
            gameLogService.append(gameData, GameLog.textCardText(
                    "All damage that would be dealt to ", target.getCard(), " this turn is prevented."));
        }
    }

    private void allByTargetCreatures(GameData gameData, StackEntry entry, PreventDamageEffect e) {
        List<UUID> targetIds = entry.targetsForEffect(e);
        if ((targetIds == null || targetIds.isEmpty()) && entry.getTargetId() != null) {
            // Single-target activated ability path (e.g. Resistance Fighter) stores the target
            // in the scalar targetId rather than the flat targetIds list.
            targetIds = List.of(entry.getTargetId());
        }
        if (targetIds == null || targetIds.isEmpty()) return;

        boolean combatOnly = e.combatOnly();

        for (UUID targetId : targetIds) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null) continue;

            addPreventionOnPermanent(gameData, entry, e, targetId, Duration.UNTIL_END_OF_TURN);
            gameLogService.append(gameData, GameLog.textCardText(
                    "All " + (combatOnly ? "combat damage " : "damage "), target.getCard(),
                    " would deal this turn is prevented."));
            log.info("Game {} - {} prevented from dealing {}damage this turn",
                    gameData.id, target.getCard().getName(), combatOnly ? "combat " : "");
        }
    }

    /** One prevention on each permanent the effect's dealers name now, none of them targeted. */
    private void allByPermanents(GameData gameData, StackEntry entry, PreventDamageEffect e) {
        for (Permanent dealer : subjectResolutionService.permanents(gameData, entry, e, e.dealers())) {
            addPreventionOnPermanent(gameData, entry, e, dealer.getId(), Duration.UNTIL_END_OF_TURN);
            gameLogService.append(gameData, GameLog.textCardText(
                    "All " + (e.combatOnly() ? "combat damage " : "damage "), dealer.getCard(),
                    " would deal this turn is prevented."));
        }
    }

    private void allByTargetCreatureWhileSourceRemains(GameData gameData, StackEntry entry,
                                                       PreventDamageEffect effect) {
        UUID sourcePermanentId = entry.getSourcePermanentId();
        if (sourcePermanentId == null || gameQueryService.findPermanentById(gameData, sourcePermanentId) == null) {
            return;
        }

        List<UUID> targetIds = entry.targetsForEffect(effect);
        if ((targetIds == null || targetIds.isEmpty()) && entry.getTargetId() != null) {
            targetIds = List.of(entry.getTargetId());
        }
        if (targetIds == null) {
            return;
        }

        for (UUID targetId : targetIds) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null || !gameQueryService.isCreature(gameData, target)) {
                continue;
            }
            gameData.addFloatingEffect(new FloatingContinuousEffect(
                    UUID.randomUUID(), entry.getCard().getName(), sourcePermanentId,
                    entry.getControllerId(), effect, target.getId(), null, null,
                    Duration.WHILE_SOURCE_REMAINS, 0));
            gameLogService.append(gameData, GameLog.textCardText(
                    "All damage ", target.getCard(),
                    " would deal is prevented for as long as this source remains on the battlefield."));
        }
    }

    private void allByTargetPermanentUntilNextTurn(GameData gameData, StackEntry entry, PreventDamageEffect e) {
        UUID targetId = entry.getTargetId();
        UUID controllerId = entry.getControllerId();
        if (targetId == null || controllerId == null) return;

        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) return;

        addPreventionOnPermanent(gameData, entry, e, targetId, Duration.UNTIL_YOUR_NEXT_TURN);
        gameLogService.append(gameData, GameLog.textCardText(
                "All damage ", target.getCard(), " would deal is prevented until its controller's next turn."));
        log.info("Game {} - {} prevented from dealing damage until next turn", gameData.id, target.getCard().getName());
    }

    private void allToAndByTargetPermanentUntilNextTurn(GameData gameData, StackEntry entry, PreventDamageEffect e) {
        UUID targetId = entry.getTargetId();
        UUID controllerId = entry.getControllerId();
        if (targetId == null || controllerId == null) return;

        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) return;

        addPreventionOnPermanent(gameData, entry, e, targetId, Duration.UNTIL_YOUR_NEXT_TURN);
        gameLogService.append(gameData, GameLog.textCardText(
                "All damage that would be dealt to and dealt by ", target.getCard(),
                " is prevented until your next turn."));
        log.info("Game {} - {} damage to and by {} prevented until next turn",
                gameData.id, target.getCard().getName(), target.getCard().getName());
    }

    private void allToSelf(GameData gameData, StackEntry entry, PreventDamageEffect e) {
        boolean combatOnly = e.combatOnly();
        UUID sourceId = entry.getSourcePermanentId();
        if (sourceId == null) return;

        Permanent source = gameQueryService.findPermanentById(gameData, sourceId);
        if (source == null) return;

        addPreventionOnPermanent(gameData, entry, e, sourceId, Duration.UNTIL_END_OF_TURN);
        if (combatOnly) {
            gameLogService.append(gameData, GameLog.textCardText(
                    "All combat damage that would be dealt to ", source.getCard(), " this turn is prevented."));
            log.info("Game {} - all combat damage to {} prevented this turn", gameData.id, source.getCard().getName());
        } else {
            gameLogService.append(gameData, GameLog.textCardText(
                    "All damage that would be dealt to ", source.getCard(), " this turn is prevented."));
            log.info("Game {} - all damage to {} prevented this turn", gameData.id, source.getCard().getName());
        }
    }

    private void allBySelf(GameData gameData, StackEntry entry, PreventDamageEffect e) {
        boolean combatOnly = e.combatOnly();
        UUID sourceId = entry.getSourcePermanentId();
        if (sourceId == null) return;

        Permanent source = gameQueryService.findPermanentById(gameData, sourceId);
        if (source == null) return;

        addPreventionOnPermanent(gameData, entry, e, sourceId, Duration.UNTIL_END_OF_TURN);
        gameLogService.append(gameData, GameLog.textCardText(
                "All " + (combatOnly ? "combat damage " : "damage "), source.getCard(),
                " would deal this turn is prevented."));
        log.info("Game {} - {} prevented from dealing {}damage this turn",
                gameData.id, source.getCard().getName(), combatOnly ? "combat " : "");
    }

    /**
     * Puts the prevention {@code effect} in force as a floating effect (CR 611.2a, CR 615) that applies to
     * {@code playerId}, or to every player when that is {@code null}, for {@code duration}.
     */
    private static void addPrevention(GameData gameData, StackEntry entry, PreventDamageEffect effect,
                                      UUID playerId, Duration duration) {
        gameData.addFloatingEffect(FloatingContinuousEffect.onPlayer(entry.getCard().getName(),
                entry.getSourcePermanentId(), entry.getControllerId(), effect, playerId, duration));
    }

    /** As {@link #addPrevention}, for the one permanent {@code permanentId}. */
    private static void addPreventionOnPermanent(GameData gameData, StackEntry entry, PreventDamageEffect effect,
                                                 UUID permanentId, Duration duration) {
        gameData.addFloatingEffect(FloatingContinuousEffect.onPermanent(entry.getCard().getName(),
                entry.getSourcePermanentId(), entry.getControllerId(), effect, permanentId, duration));
    }

    private int evaluate(GameData gameData, StackEntry entry, PreventDamageEffect e) {
        return amountEvaluationService.evaluate(gameData, e.amount(), AmountContext.forStackEntry(entry, null));
    }
}
