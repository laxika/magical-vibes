package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.service.battlefield.PermanentCopierService;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import java.util.List;
import java.util.ArrayList;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Resolves per-opponent attacking-copy triggers. */
@Component
@RequiredArgsConstructor
public class CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffectHandler
        implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final TokenCopySupport tokenCopySupport;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect rawEffect) {
        var effect = (CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect) rawEffect;
        UUID attackerId = entry.getTargetId() != null ? entry.getTargetId() : entry.getSourcePermanentId();
        Permanent liveAttacker = attackerId == null
                ? null : gameQueryService.findPermanentById(gameData, attackerId);
        Permanent attacker = copyableAttacker(gameData, liveAttacker, entry);
        if (attacker == null || !gameQueryService.isCreature(gameData, attacker)) {
            return;
        }
        if (effect.chosenOpponents() != null) {
            createTokenCopies(gameData, entry, effect, attacker, entry.getControllerId(),
                    subjectResolutionService.players(gameData, entry, effect, effect.chosenOpponents()));
            return;
        }

        UUID defendingPlayerId = defendingPlayerId(gameData, liveAttacker, entry);
        if (defendingPlayerId == null || !gameData.playerIds.contains(defendingPlayerId)) {
            return;
        }
        List<UUID> opponents = gameData.orderedPlayerIds.stream()
                .filter(id -> !id.equals(entry.getControllerId()) && !id.equals(defendingPlayerId)).toList();
        if (effect.mayCreate()) {
            chooseThenCreate(gameData, entry, effect, attacker, opponents);
        } else {
            createTokenCopies(gameData, entry, effect, attacker, entry.getControllerId(), opponents);
        }
    }

    /**
     * "For each opponent other than defending player, you may create a token": a "you may" for each of them, the ones
     * accepted adding up to one CHOOSE step, then the tokens of all of them at once.
     */
    private void chooseThenCreate(GameData gameData, StackEntry entry,
                                  CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect effect,
                                  Permanent attacker, List<UUID> opponents) {
        if (opponents.isEmpty()) {
            return;
        }
        String copy = "Create a tapped and attacking token copy of "
                + FaceDownVisibility.ref(gameData, attacker).renderPublic() + " attacking ";
        List<CardEffect> steps = new ArrayList<>();
        for (UUID opponentId : opponents) {
            steps.add(new MayEffect(new ChoosePlayerEffect(Subjects.player(opponentId), "an opponent"),
                    copy + gameData.playerIdToName.get(opponentId) + "?"));
        }
        steps.add(new RepeatEffect(new RepeatEffect.AddingUpEnds(StepKind.CHOOSE), null));
        steps.add(effect.chosenFor(Subjects.playersThisWay(StepKind.CHOOSE)));
        entry.beginAddingUp(StepKind.CHOOSE);
        entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, steps);
    }

    /**
     * The defending player of the attack ability {@code entry}: that of what the attacker was made to attack since it
     * triggered, else the one recorded then, whoever controls the attacked planeswalker now (CR 508.5).
     */
    private UUID defendingPlayerId(GameData gameData, Permanent liveAttacker, StackEntry entry) {
        UUID attackTargetId = liveAttacker == null ? null : liveAttacker.getAttackTarget();
        return attackTargetId == null || attackTargetId.equals(entry.getAttackedTargetId())
                ? gameQueryService.defendingPlayerOf(gameData, entry)
                : gameQueryService.defendingPlayerOfAttackTarget(gameData, attackTargetId);
    }

    private void createTokenCopies(GameData gameData, StackEntry entry,
                                 CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect effect,
                                 Permanent attacker, UUID controllerId, List<UUID> opponents) {
        if (opponents.isEmpty()) {
            return;
        }
        var tokenCopyEffect = CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                .except(effect.removeLegendary() ? CopyExceptions.notLegendary() : CopyExceptions.NONE)
                .tappedAndAttacking();
        if (effect.exileAtEndOfCombat()) {
            tokenCopyEffect = tokenCopyEffect.exiledAtEndOfCombat();
        } else if (effect.exileAtEndStep()) {
            tokenCopyEffect = tokenCopyEffect.exiledAtNextEndStep();
        }
        if (!effect.exileAtEndOfCombat()) {
            tokenCopySupport.createTokenCopiesAttackingEachOpponent(gameData, entry, List.of(PermanentCopierService.cardToCopy(attacker)),
                    controllerId, tokenCopyEffect, opponents, null);
            return;
        }
        tokenCopySupport.createTokenCopiesAttackingEachOpponentOrTheirPlaneswalkers(gameData, entry,
                List.of(PermanentCopierService.cardToCopy(attacker)), controllerId, tokenCopyEffect, opponents);
    }

    private Permanent copyableAttacker(GameData gameData, Permanent liveAttacker, StackEntry entry) {
        if (liveAttacker != null && gameQueryService.isCreature(gameData, liveAttacker)) {
            return liveAttacker;
        }
        Permanent snapshot = entry.getSourcePermanentSnapshot();
        return snapshot != null && snapshot.getCard().hasType(CardType.CREATURE) ? snapshot : null;
    }
}
