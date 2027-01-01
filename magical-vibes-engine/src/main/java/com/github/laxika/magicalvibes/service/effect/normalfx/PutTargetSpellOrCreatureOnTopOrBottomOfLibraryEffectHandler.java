package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutOnLibraryEndsEffect;
import com.github.laxika.magicalvibes.model.effect.PutTargetSpellOrCreatureOnTopOrBottomOfLibraryEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.NormalEffectHandlerBean;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Asks the owner of each target, in turn order (CR 101.4), for the end of their library it goes to. Nothing moves
 * before the last answer, which makes the move of them all the next step ({@link PutOnLibraryEndsEffect}). What no card
 * of would reach a library (a token, a copy of a spell, a spell its cast sends elsewhere) moves with the rest unasked.
 */
@Component
@RequiredArgsConstructor
public class PutTargetSpellOrCreatureOnTopOrBottomOfLibraryEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutTargetSpellOrCreatureOnTopOrBottomOfLibraryEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        List<UUID> targetIds = entry.targetsForEffect(effect);
        if (targetIds.isEmpty() && entry.getTargetId() != null) {
            targetIds = List.of(entry.getTargetId());
        }
        List<UUID> asked = new ArrayList<>();
        List<UUID> unasked = new ArrayList<>();
        for (UUID targetId : new LinkedHashSet<>(targetIds)) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, targetId);
            StackEntry spell = permanent == null ? spell(gameData, targetId) : null;
            if (permanent == null && spell == null) {
                continue;
            }
            boolean reachesLibrary = permanent != null
                    ? !permanent.getCard().isToken() : SpellDeparture.reachesLibrary(spell);
            (reachesLibrary ? asked : unasked).add(targetId);
        }
        List<UUID> turnOrder = SubjectResolutionService.apnapOrder(gameData);
        asked.sort(Comparator.comparingInt(objectId -> turnOrder.indexOf(ownerId(gameData, objectId))));
        if (asked.isEmpty()) {
            if (!unasked.isEmpty()) {
                entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1,
                        List.of(new PutOnLibraryEndsEffect(unasked, List.of())));
            }
            return;
        }
        ask(gameData, asked, unasked, List.of());
    }

    /**
     * Records {@code toBottom} for the object {@code choice} asked about, then asks about the next one, or makes the
     * move of them all the step the parked resolution goes on with. Returns whether it asked.
     */
    public boolean answer(GameData gameData, ChoiceContext.ObjectLibraryEndChoice choice, boolean toBottom) {
        List<UUID> topIds = new ArrayList<>(choice.topIds());
        List<UUID> bottomIds = new ArrayList<>(choice.bottomIds());
        (toBottom ? bottomIds : topIds).add(choice.objectIds().getFirst());
        List<UUID> remaining = choice.objectIds().subList(1, choice.objectIds().size());
        if (!remaining.isEmpty()) {
            ask(gameData, remaining, topIds, bottomIds);
            return true;
        }
        gameData.pendingEffectResolutionEntry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex,
                List.of(new PutOnLibraryEndsEffect(topIds, bottomIds)));
        return false;
    }

    private void ask(GameData gameData, List<UUID> objectIds, List<UUID> topIds, List<UUID> bottomIds) {
        UUID objectId = objectIds.getFirst();
        Permanent permanent = gameQueryService.findPermanentById(gameData, objectId);
        interactionHandlerRegistry.begin(gameData,
                new ChoiceContext.ObjectLibraryEndChoice(objectIds, topIds, bottomIds).askedOf(
                        ownerId(gameData, objectId), permanent != null
                                ? FaceDownVisibility.ref(gameData, permanent)
                                : FaceDownVisibility.ref(gameData, spell(gameData, objectId))));
    }

    private UUID ownerId(GameData gameData, UUID objectId) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, objectId);
        return permanent != null ? SubjectResolutionService.ownerOfLive(gameData, permanent)
                : spell(gameData, objectId).getOwnerId();
    }

    private StackEntry spell(GameData gameData, UUID objectId) {
        StackEntry spell = gameQueryService.findStackEntryByCardId(gameData, objectId);
        return spell == null || spell.getEntryType().isAbility() ? null : spell;
    }
}
