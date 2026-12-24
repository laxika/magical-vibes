package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CreatureDamageRedirectShield;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSourceChoiceSupport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * A source of damage chosen for a prevention or redirection shield (CR 609.7a: the source is chosen as the effect is
 * created; CR 615.1: the shield then watches for that source's damage). Every one of these choices adds one shield made
 * from the chosen source and its context and logs it; they differ only in the shield. The chosen source must still be
 * findable (a permanent, a spell, or an object a shield or the stack still refers to), else the answer is refused and
 * the prompt stays. Ends with {@link Epilogue#SBA_MAY_THEN_AUTO_PASS}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DamageSourceShieldContinuation implements PermanentChoiceContinuation<PermanentChoiceContext> {

    private final DamageSourceChoiceSupport damageSourceChoiceSupport;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Set<Class<? extends PermanentChoiceContext>> contextTypes() {
        return Set.of(PermanentChoiceContext.RedirectCreatureDamageSourceChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext context, UUID sourceId) {
        if (damageSourceChoiceSupport.sourceCard(gameData, sourceId) == null) {
            throw new IllegalStateException("Chosen damage source no longer exists");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID sourceId) {
        redirect(gameData, sourceId, damageSourceChoiceSupport.sourceCard(gameData, sourceId),
                (PermanentChoiceContext.RedirectCreatureDamageSourceChoice) context);
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    private void redirect(GameData gameData, UUID permanentId, Card chosenCard,
                          PermanentChoiceContext.RedirectCreatureDamageSourceChoice redirectSource) {
        gameData.addShield(new CreatureDamageRedirectShield(
                redirectSource.protectedCreatureId(), permanentId,
                CreatureDamageRedirectShield.UNLIMITED, redirectSource.redirectTargetId()));
        gameData.addWaitingDamageSource(permanentId, chosenCard);

        Permanent protectedPerm = gameQueryService.findPermanentById(gameData, redirectSource.protectedCreatureId());
        GameText protectedName = protectedPerm != null ? GameText.of(FaceDownVisibility.ref(gameData, protectedPerm))
                : GameText.plain("target creature");
        Permanent redirectPerm = gameQueryService.findPermanentById(gameData, redirectSource.redirectTargetId());
        GameText redirectName = redirectPerm != null ? GameText.of(FaceDownVisibility.ref(gameData, redirectPerm))
                : GameText.plain("another creature");
        gameLogService.append(gameData, GameLog.builder().text("All damage ").card(chosenCard)
                .text(" would deal to ").text(protectedName).text(" this turn is dealt to ").text(redirectName)
                .text(" instead.").build());
        log.info("Game {} - {} chose {} as creature damage redirect source", gameData.id,
                gameData.playerIdToName.get(redirectSource.controllerId()), chosenCard.getName());
    }
}
