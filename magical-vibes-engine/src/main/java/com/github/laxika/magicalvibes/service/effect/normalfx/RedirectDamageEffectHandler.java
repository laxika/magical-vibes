package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DamageMatch;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PreventedAmount;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Puts a spell's or ability's {@link RedirectDamageEffect} in force as a floating effect (CR 611.2a). What it names as
 * it resolves (a target, "this creature", a chosen source) is written into it, its destination included; a set
 * ("creatures you control") stays a set, judged as each damage would be dealt (CR 611.2c).
 */
@Component
@RequiredArgsConstructor
public class RedirectDamageEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;
    private final DamageMatchNaming damageMatchNaming;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RedirectDamageEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        RedirectDamageEffect redirection = withDestinationNamed(gameData, entry, (RedirectDamageEffect) effect);
        DamageMatch damage = redirection == null ? null
                : withRecipientsNamed(gameData, entry, effect, redirection.damage());
        if (damage == null || isOnlyDealtTo(damage, redirection.destinationId())) {
            return;
        }
        if (redirection.amount() instanceof PreventedAmount.Next next) {
            int amount = amountEvaluationService.evaluate(gameData, next.amount(), AmountContext.forStackEntry(entry,
                    gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())));
            if (amount <= 0) {
                return;
            }
            redirection = redirection.next(new Fixed(amount));
        }
        for (DamageMatch named : damageMatchNaming.withSourcesNamed(gameData, entry, effect, damage)) {
            RedirectDamageEffect inForce = redirection.inForceAs(named);
            gameData.addShield(entry.getCard().getName(), entry.getSourcePermanentId(), entry.getControllerId(), null,
                    inForce, inForce.duration());
            log(gameData, entry, inForce);
        }
    }

    /** {@code redirection} to the permanent or player it names now, or {@code null} when there is none. */
    private RedirectDamageEffect withDestinationNamed(GameData gameData, StackEntry entry,
                                                      RedirectDamageEffect redirection) {
        if (redirection.isToItsController()) {
            return redirection;
        }
        Permanent permanent = redirection.toPermanent() == null ? null
                : subjectResolutionService.permanent(gameData, entry, redirection, redirection.toPermanent());
        if (permanent != null) {
            return redirection.withPermanentNamed(permanent.getId());
        }
        UUID playerId = redirection.toPlayer() == null ? null
                : subjectResolutionService.player(gameData, entry, redirection, redirection.toPlayer());
        return playerId == null ? null : redirection.withPlayerNamed(playerId);
    }

    /** {@code damage} dealt to what the spell or ability names now, or {@code null} when none of it is there. */
    private DamageMatch withRecipientsNamed(GameData gameData, StackEntry entry, CardEffect effect,
                                            DamageMatch damage) {
        PermanentSubject permanents = damage.permanents();
        if (permanents != null && !permanents.isSet()) {
            Permanent recipient = subjectResolutionService.permanent(gameData, entry, effect, permanents);
            permanents = recipient == null ? null : Subjects.named(recipient.getId());
        }
        PlayerSubject players = damage.players();
        if (players != null && !DamageMatchNaming.isJudgedLater(players)) {
            UUID playerId = subjectResolutionService.player(gameData, entry, effect, players);
            players = playerId == null ? null : Subjects.player(playerId);
        }
        return permanents == null && players == null ? null : damage.withRecipients(permanents, players);
    }

    /** Whether {@code damage} is only dealt to {@code id} anyway, so that redirecting it there does nothing. */
    private static boolean isOnlyDealtTo(DamageMatch damage, UUID id) {
        return id != null && (damage.permanents() == null ? Subjects.player(id).equals(damage.players())
                : damage.players() == null && Subjects.named(id).equals(damage.permanents()));
    }

    private void log(GameData gameData, StackEntry entry, RedirectDamageEffect inForce) {
        String amount = inForce.amount() instanceof PreventedAmount.Next ? "the next " + inForce.left() + " " : "all ";
        String kind = inForce.damage().damage() == DamageMatch.DamageKind.COMBAT ? "combat damage" : "damage";
        GameLog.Builder line = GameLog.builder().card(entry.getCard()).text(" will redirect " + amount + kind);
        GameText.ObjectRef dealer = damageMatchNaming.dealer(gameData, inForce.damage());
        if (dealer != null) {
            line.text(" from ").ref(dealer);
        }
        if (inForce.damage().permanents() instanceof PermanentSubject.Named(UUID recipientId)) {
            line.text(" dealt to ").text(name(gameData, recipientId));
        }
        line.text(" to ").text(inForce.isToItsController() ? GameText.plain("its controller")
                : name(gameData, inForce.destinationId()));
        gameLogService.append(gameData, line.text(inForce.amount() instanceof PreventedAmount.NextTime
                ? ", once." : ".").build());
    }

    private GameText name(GameData gameData, UUID id) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, id);
        return permanent != null ? GameText.of(FaceDownVisibility.ref(gameData, permanent))
                : GameText.plain(gameData.playerIdToName.get(id));
    }
}
