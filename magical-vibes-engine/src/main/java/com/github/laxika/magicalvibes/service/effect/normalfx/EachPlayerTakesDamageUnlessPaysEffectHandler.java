package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerTakesDamageUnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link EachPlayerTakesDamageUnlessPaysEffect}: each player in APNAP order may pay
 * {@code manaCost} or take {@code damage}. Sequencing uses
 * {@link GameData#eachPlayerDamageUnlessPaysRemaining}.
 *
 * <p>{@link #offerToPlayers} exposes the same pay-or-take-damage queue to other effects that derive
 * a different payer list — including one with repeats, where a player is asked once per qualifying
 * object rather than once overall (Stench of Evil, one prompt per land destroyed).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EachPlayerTakesDamageUnlessPaysEffectHandler implements NormalEffectHandlerBean {

    private final DealDamageEffectHandler dealDamageEffectHandler;
    private final com.github.laxika.magicalvibes.service.battlefield.GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EachPlayerTakesDamageUnlessPaysEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        offer(gameData, entry, (EachPlayerTakesDamageUnlessPaysEffect) effect, apnapOrder(gameData), false);
    }

    /**
     * Queues one pay-or-take-damage prompt per entry in {@code payers} (order preserved, duplicates
     * meaningful) and offers the first. No-op when the list is empty.
     */
    public void offerToPlayers(GameData gameData, StackEntry entry,
            EachPlayerTakesDamageUnlessPaysEffect effect, List<UUID> payers) {
        offer(gameData, entry, effect, payers, true);
    }

    private void offer(GameData gameData, StackEntry entry,
            EachPlayerTakesDamageUnlessPaysEffect effect, List<UUID> payers, boolean batchDamage) {
        gameData.eachPlayerDamageUnlessPaysBatched = batchDamage;
        gameData.eachPlayerDamageUnlessPaysRemaining.clear();
        gameData.eachPlayerDamageUnlessPaysDeclined.clear();
        if (payers.isEmpty()) {
            return;
        }
        if (payers.size() > 1) {
            gameData.eachPlayerDamageUnlessPaysRemaining.addAll(payers.subList(1, payers.size()));
        }
        offerPay(gameData, entry, effect, payers.getFirst(), entry.getControllerId());
    }

    /**
     * After a player's may-pay decision: when the prompts are not batched (each player once, e.g.
     * Lim-Dul's Hex) damage is dealt to a player who declined right away; otherwise remember that they declined/couldn't pay, then offer the
     * next remaining player. Once every prompt is answered the declined damage is dealt at the same
     * time, one combined amount per player, so a single prevention shield covers all of it.
     * Called from {@code MayPenaltyChoiceHandlerService}.
     */
    public void afterPlayerDecision(GameData gameData, PendingMayAbility ability,
            EachPlayerTakesDamageUnlessPaysEffect effect, UUID playerId, boolean paid) {
        if (!gameData.eachPlayerDamageUnlessPaysBatched) {
            if (!paid) {
                dealDamageToPlayer(gameData, ability, playerId, effect.damage());
            }
            offerNext(gameData, ability, effect);
            return;
        }
        if (!paid) {
            gameData.eachPlayerDamageUnlessPaysDeclined.add(playerId);
        }
        if (!gameData.eachPlayerDamageUnlessPaysRemaining.isEmpty()) {
            offerNext(gameData, ability, effect);
            return;
        }
        List<UUID> declined = new ArrayList<>(gameData.eachPlayerDamageUnlessPaysDeclined);
        gameData.eachPlayerDamageUnlessPaysDeclined.clear();
        Map<UUID, Integer> promptsDeclined = new LinkedHashMap<>();
        for (UUID declinedPlayerId : declined) {
            promptsDeclined.merge(declinedPlayerId, 1, Integer::sum);
        }
        promptsDeclined.forEach((declinedPlayerId, count) ->
                dealDamageToPlayer(gameData, ability, declinedPlayerId, effect.damage() * count));
    }

    private void offerNext(GameData gameData, PendingMayAbility ability,
            EachPlayerTakesDamageUnlessPaysEffect effect) {
        if (gameData.eachPlayerDamageUnlessPaysRemaining.isEmpty()) {
            return;
        }
        UUID next = gameData.eachPlayerDamageUnlessPaysRemaining.removeFirst();
        UUID sourceControllerId = sourceControllerId(gameData, ability);
        StackEntry synthetic = StackEntry.carrier(ability.sourceCard(),
                sourceControllerId,
                ability.sourceCard().getName() + "'s ability",
                new ArrayList<>(List.of(effect)),
                next, ability.sourcePermanentId());
        offerPay(gameData, synthetic, effect, next, sourceControllerId);
    }

    private void offerPay(GameData gameData, StackEntry entry,
            EachPlayerTakesDamageUnlessPaysEffect effect, UUID playerId, UUID sourceControllerId) {
        // Always prompt — paying mana is a choice (as an UnlessPaysEffect mana ransom is).
        // Accept-without-mana falls through to damage in the may-choice handler.
        GameText prompt = GameText.builder()
                .text("Pay " + effect.manaCost() + "? If you don't, ")
                .ref(FaceDownVisibility.ref(gameData, entry))
                .text(" deals " + effect.damage() + " damage to you.")
                .build();
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                entry.getCard(), playerId, List.of(effect), prompt,
                sourceControllerId, effect.manaCost(), entry.getSourcePermanentId()));
    }

    private void dealDamageToPlayer(GameData gameData, PendingMayAbility ability, UUID playerId, int amount) {
        UUID sourceControllerId = sourceControllerId(gameData, ability);
        DealDamageEffect damage =
                DealDamageEffect.to(Subjects.targetPlayer(), amount);
        StackEntry damageEntry = StackEntry.carrier(ability.sourceCard(), sourceControllerId,
                ability.sourceCard().getName() + "'s ability", new ArrayList<>(List.of(damage)),
                playerId, ability.sourcePermanentId());
        dealDamageEffectHandler.resolve(gameData, damageEntry, damage);
    }

    /**
     * The damage source's controller: the id stamped onto the prompt when it was queued (a sorcery
     * has no source permanent to look up, and its controller may well be the player being asked),
     * falling back to the source permanent's controller and then to the other player.
     */
    private UUID sourceControllerId(GameData gameData, PendingMayAbility ability) {
        UUID stamped = ability.targetCardId();
        if (stamped != null && gameData.playerIds.contains(stamped)) {
            return stamped;
        }
        UUID sourceControllerId = gameQueryService.findPermanentController(gameData, ability.sourcePermanentId());
        if (sourceControllerId != null) {
            return sourceControllerId;
        }
        return gameData.orderedPlayerIds.stream()
                .filter(pid -> !pid.equals(ability.controllerId()))
                .findFirst()
                .orElse(ability.controllerId());
    }

    private static List<UUID> apnapOrder(GameData gameData) {
        List<UUID> ordered = new ArrayList<>(gameData.orderedPlayerIds);
        int activeIndex = ordered.indexOf(gameData.activePlayerId);
        if (activeIndex <= 0) {
            return ordered;
        }
        List<UUID> rotated = new ArrayList<>(ordered.subList(activeIndex, ordered.size()));
        rotated.addAll(ordered.subList(0, activeIndex));
        return rotated;
    }
}
