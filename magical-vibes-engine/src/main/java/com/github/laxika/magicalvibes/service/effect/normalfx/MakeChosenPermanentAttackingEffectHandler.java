package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MakeChosenPermanentAttackingEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class MakeChosenPermanentAttackingEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final PlayerInputService playerInputService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MakeChosenPermanentAttackingEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var attack = (MakeChosenPermanentAttackingEffect) effect;
        if (attack.attacked() != null) {
            UUID attackedId = subjectResolutionService.player(gameData, entry, effect, attack.attacked());
            if (attackedId == null) {
                return;
            }
            for (Permanent creature : subjectResolutionService.permanents(gameData, entry, effect, attack.permanents())) {
                if (gameQueryService.isCreature(gameData, creature)) {
                    creature.enterAttacking(true);
                    creature.setAttackTarget(attackedId);
                }
            }
            return;
        }
        Permanent permanent = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (permanent == null || !gameQueryService.isCreature(gameData, permanent)) {
            return;
        }

        UUID attackingPlayerId = entry.getTargetId();
        Set<UUID> attackTargetIds = currentAttackTargetIds(gameData, attackingPlayerId);
        List<UUID> playerIds = attackTargetIds.stream().filter(gameData.playerIds::contains).toList();
        List<UUID> permanentIds = attackTargetIds.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(candidate -> candidate != null && !gameQueryService.cantBeChosen(gameData, candidate)
                        && (gameQueryService.isPlaneswalker(gameData, candidate)
                        || gameQueryService.isBattle(gameData, candidate)
                        && !entry.getControllerId().equals(candidate.getProtectorPlayerId())))
                .map(Permanent::getId)
                .toList();
        if (playerIds.isEmpty() && permanentIds.isEmpty()) {
            // Nothing legal to attack (e.g. the only attacked object is a battle this player protects),
            // so the permanent does not attack and there is no choice to offer.
            return;
        }
        if (playerIds.size() + permanentIds.size() == 1) {
            permanent.enterAttacking(true);
            permanent.setAttackTarget(playerIds.isEmpty() ? permanentIds.getFirst() : playerIds.getFirst());
            return;
        }

        // The ability itself says "choose a player or planeswalker that opponent is attacking".
        playerInputService.beginAnyTargetChoice(gameData, entry.getControllerId(), permanentIds, playerIds,
                new PermanentChoiceContext.ChosenPermanentAttackTarget(permanent.getId(), attackingPlayerId),
                GameText.builder().text("Choose the player, planeswalker, or battle for ")
                        .ref(FaceDownVisibility.ref(gameData, permanent)).text(" to attack.").build());
    }

    private Set<UUID> currentAttackTargetIds(GameData gameData, UUID attackingPlayerId) {
        Set<UUID> attackTargetIds = new LinkedHashSet<>();
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(attackingPlayerId, List.of())) {
            if (permanent.isAttacking() && permanent.getAttackTarget() != null) {
                attackTargetIds.add(permanent.getAttackTarget());
            }
        }
        return attackTargetIds;
    }
}
