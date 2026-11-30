package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentThenEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SacrificePermanentThenEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final PlayerInputService playerInputService;
    private final SchemeAbandonSupport schemeAbandonSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SacrificePermanentThenEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (SacrificePermanentThenEffect) effect;
        if (e.filter() instanceof PermanentIsSourcePermanentPredicate
                && gameData.isFaceUpScheme(entry.getCard())) {
            // A face-up scheme in the command zone is abandoned, never sacrificed (CR 701.33b).
            if (schemeAbandonSupport.abandon(gameData, entry.getCard(), null) && e.thenEffect() != null) {
                entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(e.thenEffect()));
            }
            return;
        }

        UUID controllerId = entry.getControllerId();
        String playerName = gameData.playerIdToName.get(controllerId);
        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceCardId(entry.getCard().getId())
                .withSourceControllerId(controllerId)
                .withSourcePermanentId(entry.getSourcePermanentId())
                .withTargetCardId(targetCardId(entry))
                .withTriggeringPermanentId(entry.getTriggeringPermanentId());

        UUID grantingPermanentId = e.onlyGrantingPermanent() || e.excludeGrantingPermanent()
                ? entry.requireGrantingPermanentId() : null;
        List<UUID> validIds = new ArrayList<>();
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield != null) {
            for (Permanent p : battlefield) {
                if (e.onlyGrantingPermanent() && !p.getId().equals(grantingPermanentId)
                        || e.excludeGrantingPermanent() && p.getId().equals(grantingPermanentId)) {
                    continue;
                }
                boolean excluded = e.onlyGrantingPermanent()
                        ? gameQueryService.cantBeSacrificed(gameData, p)
                        : gameQueryService.cantBeChosenToSacrifice(gameData, p, e.filter());
                if (!excluded
                        && predicateEvaluationService.matchesPermanentPredicate(p, e.filter(), filterContext)) {
                    validIds.add(p.getId());
                }
            }
        }

        if (validIds.isEmpty()) {
            String logEntry = playerName + " has no " + e.permanentDescription() + " to sacrifice.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} has no {} to sacrifice for {}",
                    gameData.id, playerName, e.permanentDescription(), entry.getCard().getName());
            if (e.thenWithoutSacrifice() && !e.reflexive() && e.thenEffect() != null) {
                entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(e.thenEffect()));
            }
            return;
        }

        var sacrificeContext = new PermanentChoiceContext.SacrificePermanentThen(
                controllerId, entry.getCard(), e.thenEffect(), entry.getSourcePermanentId(), e.reflexive());
        String prompt = entry.getCard().getName() + " — Choose " + e.permanentDescription() + " to sacrifice.";
        gameData.interaction.setPermanentChoiceContext(sacrificeContext);
        if (e.onlyGrantingPermanent()) {
            playerInputService.beginRulePermanentChoice(gameData, controllerId, validIds, sacrificeContext, prompt);
        } else {
            playerInputService.beginPermanentChoice(gameData, controllerId, validIds, prompt);
        }

        String logEntry = playerName + " is choosing " + e.permanentDescription() + " to sacrifice.";
        gameLogService.append(gameData, GameLog.text(logEntry));
        log.info("Game {} - {} choosing {} to sacrifice for {}",
                gameData.id, playerName, e.permanentDescription(), entry.getCard().getName());
    
    }

    private UUID targetCardId(StackEntry entry) {
        if (entry.getTargetId() != null) {
            return entry.getTargetId();
        }
        if (entry.getTargetCardIds() != null && !entry.getTargetCardIds().isEmpty()) {
            return entry.getTargetCardIds().getFirst();
        }
        return null;
    }
}
