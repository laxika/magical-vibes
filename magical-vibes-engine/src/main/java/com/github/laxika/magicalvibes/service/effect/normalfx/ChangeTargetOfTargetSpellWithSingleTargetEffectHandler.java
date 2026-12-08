package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChangeTargetOfTargetSpellWithSingleTargetEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChangeTargetOfTargetSpellWithSingleTargetEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final TargetRedirectionSupport targetRedirectionSupport;
    private final PsychicBattleSupport psychicBattleSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChangeTargetOfTargetSpellWithSingleTargetEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        resolve(gameData, entry.getControllerId(), entry.getTargetId(), entry.getCard(),
                entry.getSourcePermanentId(), effect);
    }

    public void resolve(GameData gameData, UUID controllerId, UUID targetCardId, Card sourceCard, CardEffect effect) {
        resolve(gameData, controllerId, targetCardId, sourceCard, null, effect);
    }

    private void resolve(GameData gameData, UUID controllerId, UUID targetCardId, Card sourceCard,
                         UUID sourcePermanentId, CardEffect effect) {
        StackEntry targetSpell = gameQueryService.findStackEntryByCardId(gameData, targetCardId);
        if (targetSpell == null) {
            return;
        }

        ChangeTargetOfTargetSpellWithSingleTargetEffect redirectEffect =
                (ChangeTargetOfTargetSpellWithSingleTargetEffect) effect;
        List<UUID> occurrences = psychicBattleSupport.targetIds(targetSpell);
        boolean onlySource = !occurrences.isEmpty()
                && occurrences.stream().allMatch(id -> Objects.equals(id, sourcePermanentId));
        boolean repeatedSourceTargetsAllowed = redirectEffect.requiresSourceTarget()
                && redirectEffect.allowsRepeatedSourceTarget() && onlySource;
        boolean namesSourceMoreThanOnce = redirectEffect.requiresSourceTarget()
                && !redirectEffect.allowsRepeatedSourceTarget() && occurrences.size() > 1;
        if ((!targetSpell.isSingleTarget() || namesSourceMoreThanOnce) && !repeatedSourceTargetsAllowed) {
            gameLogService.append(gameData, GameLog.cardTextCard(sourceCard, " has no effect (", targetSpell.getCard(), " no longer has a single target)."));
            return;
        }

        if (redirectEffect.requiresSourceTarget()
                && !onlySource) {
            gameLogService.append(gameData, GameLog.cardTextCard(sourceCard, " has no effect (", targetSpell.getCard(),
                    " doesn't target this creature)."));
            return;
        }

        if (redirectEffect.requiresTargetIsController()
                && !(occurrences.size() == 1 && occurrences.getFirst().equals(controllerId))) {
            gameLogService.append(gameData, GameLog.cardTextCard(sourceCard, " has no effect (", targetSpell.getCard(),
                    " doesn't target its controller)."));
            return;
        }

        boolean creatureTargetsOnly = redirectEffect.creatureTargetsOnly();
        if (creatureTargetsOnly && (occurrences.isEmpty() || !isCreatureId(gameData, occurrences.getFirst()))) {
            gameLogService.append(gameData, GameLog.cardTextCard(sourceCard, " has no effect (", targetSpell.getCard(), " doesn't target a creature)."));
            return;
        }

        boolean indexedTarget = targetSpell.getTargetId() == null || !targetSpell.isSingleTarget();
        List<UUID> validNewTargets = indexedTarget
                ? psychicBattleSupport.collectLegalAlternatives(gameData, targetSpell, 0)
                : targetRedirectionSupport.collectValidNewTargets(gameData, targetSpell);
        if (creatureTargetsOnly) {
            validNewTargets = validNewTargets.stream().filter(id -> isCreatureId(gameData, id)).toList();
        } else if (redirectEffect.playerTargetsOnly()) {
            validNewTargets = validNewTargets.stream().filter(gameData.orderedPlayerIds::contains).toList();
        }
        if (validNewTargets.isEmpty()) {
            gameLogService.append(gameData, GameLog.textCardText("No legal new target for ", targetSpell.getCard(), "."));
            return;
        }

        gameData.interaction.setPermanentChoiceContext(
                indexedTarget && occurrences.size() > 1 && onlySource
                        ? PermanentChoiceContext.SpellRetarget.allOccurrences(targetSpell.getTargetableId())
                        : new PermanentChoiceContext.SpellRetarget(
                        targetSpell.getTargetableId(), indexedTarget ? 0 : null));
        playerInputService.beginPermanentChoice(
                gameData,
                controllerId,
                validNewTargets,
                GameText.builder().text("Choose a new target for ").ref(FaceDownVisibility.ref(gameData, targetSpell))
                        .text(".").build()
        );
    }

    private boolean isCreatureId(GameData gameData, UUID id) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, id);
        return permanent != null && gameQueryService.isCreature(gameData, permanent);
    }
}
