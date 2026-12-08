package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CreatureDamageRedirectShield;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PlayerNextDamageRedirectShield;
import com.github.laxika.magicalvibes.model.SourcePermanentAndControllerNextDamageRedirectShield;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectNextDamageEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectRole;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedirectNextDamageEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final AmountEvaluationService amountEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RedirectNextDamageEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        RedirectNextDamageEffect e = (RedirectNextDamageEffect) effect;
        if (e.protectedRole() == RedirectRole.SOURCE_PERMANENT_AND_CONTROLLER) {
            resolveSourcePermanentAndController(gameData, entry, e);
            return;
        }
        UUID protectedId = resolveRole(gameData, entry, e.protectedRole());
        UUID destinationId = resolveRole(gameData, entry, e.destinationRole());
        // Without both ends of the redirection there is nothing to install.
        if (protectedId == null || destinationId == null) {
            return;
        }

        // Redirecting a permanent's damage to itself does nothing.
        if (protectedId.equals(destinationId)) {
            return;
        }

        Permanent source = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        int amount = e.nextEvent() || e.allThisTurn() ? 1 : amountEvaluationService.evaluate(gameData, e.amount(),
                AmountContext.forStackEntry(entry, source));
        if (!e.nextEvent() && amount <= 0) {
            return;
        }

        Permanent protectedPermanent = resolvePermanent(gameData, protectedId);
        Permanent destinationPermanent = resolvePermanent(gameData, destinationId);
        // A permanent that has left the battlefield can neither be shielded nor receive the
        // redirected damage; the shield would be inert either way.
        if (protectedPermanent == null && !gameData.playerIds.contains(protectedId)) {
            return;
        }
        if (destinationPermanent == null && !gameData.playerIds.contains(destinationId)) {
            return;
        }

        if (protectedPermanent == null) {
            if (e.allThisTurn()) {
                return;
            }
            gameData.addShield(
                    new PlayerNextDamageRedirectShield(protectedId, amount, destinationId));
        } else {
            gameData.addShield(new CreatureDamageRedirectShield(
                    protectedId, null, e.allThisTurn() ? CreatureDamageRedirectShield.UNLIMITED
                    : e.nextEvent() ? CreatureDamageRedirectShield.NEXT_EVENT : amount,
                    destinationId));
        }

        GameLog.Builder logEntry = GameLog.builder();
        if (e.allThisTurn()) {
            logEntry.text("All damage that would be dealt to ");
        } else if (e.nextEvent()) {
            logEntry.text("The next time damage would be dealt to ");
        } else {
            logEntry.text("The next " + amount + " damage that would be dealt to ");
        }
        appendActor(logEntry, gameData, protectedId, protectedPermanent);
        logEntry.text(e.nextEvent() ? " this turn, that damage is dealt to " : " this turn is dealt to ");
        appendActor(logEntry, gameData, destinationId, destinationPermanent);
        gameLogService.append(gameData, logEntry.text(" instead.").build());
        log.info("Game {} - registered next-{} redirect from {} to {}", gameData.id,
                e.nextEvent() ? "damage-event" : amount + "-damage",
                describe(gameData, protectedId, protectedPermanent),
                describe(gameData, destinationId, destinationPermanent));
    }

    private void resolveSourcePermanentAndController(GameData gameData, StackEntry entry,
                                                     RedirectNextDamageEffect effect) {
        UUID controllerId = entry.getControllerId();
        UUID destinationId = resolveRole(gameData, entry, RedirectRole.TARGET);
        if (controllerId == null || destinationId == null || !gameData.playerIds.contains(controllerId)) {
            return;
        }

        Permanent destinationPermanent = resolvePermanent(gameData, destinationId);
        if (destinationPermanent == null && !gameData.playerIds.contains(destinationId)) {
            return;
        }

        UUID sourcePermanentId = entry.getSourcePermanentId();
        Permanent sourcePermanent = resolvePermanent(gameData, sourcePermanentId);
        if (sourcePermanent == null) {
            sourcePermanentId = null;
        }

        gameData.addShield(
                new SourcePermanentAndControllerNextDamageRedirectShield(
                        sourcePermanentId, controllerId, destinationId));
        GameLog.Builder logEntry = GameLog.builder().text("The next time damage would be dealt to ");
        if (sourcePermanent == null) {
            logEntry.text("this creature");
        } else {
            logEntry.ref(FaceDownVisibility.ref(gameData, sourcePermanent));
        }
        logEntry.text(" and/or " + gameData.playerIdToName.get(controllerId) + " this turn, that damage is dealt to ");
        if (destinationPermanent == null) {
            logEntry.text(gameData.playerIdToName.get(destinationId));
        } else {
            logEntry.ref(FaceDownVisibility.ref(gameData, destinationPermanent));
        }
        gameLogService.append(gameData, logEntry.text(" instead.").build());
    }

    private UUID resolveRole(GameData gameData, StackEntry entry, RedirectRole role) {
        return switch (role) {
            case SOURCE_PERMANENT -> entry.getSourcePermanentId();
            case TARGET -> entry.getTargetId();
            case CONTROLLER -> entry.getControllerId();
            case SOURCE_PERMANENT_AND_CONTROLLER -> entry.getSourcePermanentId();
            case ENCHANTED_PERMANENT -> enchantedPermanentId(gameData, entry);
        };
    }

    /**
     * The permanent the Aura source is attached to, or {@code null} when it is not attached. If the
     * Aura has already left the battlefield, its last known attachment is used (CR 113.7a).
     */
    private UUID enchantedPermanentId(GameData gameData, StackEntry entry) {
        UUID sourceId = entry.getSourcePermanentId();
        if (sourceId == null) {
            return null;
        }
        Permanent aura = gameQueryService.findPermanentById(gameData, sourceId);
        if (aura != null) {
            return aura.getAttachedTo();
        }
        Permanent snapshot = entry.getSourcePermanentSnapshot();
        if (snapshot == null) {
            return null;
        }
        return snapshot.getAttachedTo() != null ? snapshot.getAttachedTo() : snapshot.getLastAttachedTo();
    }

    /** The permanent behind an id, or {@code null} when the id is a player's (or it has left play). */
    private Permanent resolvePermanent(GameData gameData, UUID id) {
        return gameData.playerIds.contains(id) ? null : gameQueryService.findPermanentById(gameData, id);
    }

    private void appendActor(GameLog.Builder logEntry, GameData gameData, UUID id, Permanent permanent) {
        if (permanent != null) {
            logEntry.card(permanent.getCard());
        } else {
            logEntry.text(gameData.playerIdToName.get(id));
        }
    }

    private String describe(GameData gameData, UUID id, Permanent permanent) {
        return permanent != null ? FaceDownVisibility.ref(gameData, permanent).renderPublic()
                : gameData.playerIdToName.get(id);
    }
}
