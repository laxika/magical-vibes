package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CopyControllerCastSpellEffect;
import com.github.laxika.magicalvibes.model.effect.TemptingOfferCopySpellEffect;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Resolves Tempt with Mayhem's sequential opponent copy choices. */
@Slf4j
@Component
@RequiredArgsConstructor
public class TemptingOfferCopySpellEffectHandler implements NormalEffectHandlerBean {

    private final CopyControllerCastSpellEffectHandler copySpellHandler;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return TemptingOfferCopySpellEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        TemptingOfferCopySpellEffect offer = (TemptingOfferCopySpellEffect) effect;
        UUID controllerId = offer.abilityControllerId() != null
                ? offer.abilityControllerId() : entry.getControllerId();
        if (controllerId == null) {
            return;
        }

        StackEntry spellSnapshot = offer.spellSnapshot();
        if (spellSnapshot == null) {
            spellSnapshot = findTargetSpell(gameData, entry.getTargetId());
            if (spellSnapshot == null) {
                return;
            }
            spellSnapshot = new StackEntry(spellSnapshot);
        }
        if (spellSnapshot.getCard() == null || spellSnapshot.getCard().isCantBeCopied()) {
            return;
        }

        List<UUID> opponents = offer.remainingOpponentIds() == null
                ? new ArrayList<>(SubjectResolutionService
                        .apnapOpponents(gameData, controllerId))
                : new ArrayList<>(offer.remainingOpponentIds());
        opponents.removeIf(id -> !gameData.playerIds.contains(id));
        if (!opponents.isEmpty()) {
            promptNext(gameData, entry.getCard(), new TemptingOfferCopySpellEffect(
                    spellSnapshot, List.copyOf(opponents), controllerId, offer.controllerCopies()));
            return;
        }

        for (int i = 0; i < offer.controllerCopies(); i++) {
            copyFor(gameData, entry, spellSnapshot, controllerId);
        }
    }

    public void promptNext(GameData gameData, Card sourceCard, TemptingOfferCopySpellEffect effect) {
        UUID opponentId = effect.remainingOpponentIds().getFirst();
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                sourceCard,
                opponentId,
                List.of(effect),
                GameText.builder()
                        .text("Copy the spell? If you do, ")
                        .ref(FaceDownVisibility.ref(gameData, sourceCard))
                        .text("'s controller copies it again.")
                        .build()));
        log.info("Game {} - offering {} the {} spell-copy choice", gameData.id,
                gameData.playerIdToName.get(opponentId), sourceCard.getName());
    }

    /**
     * Applies one opponent's answer: an accepting opponent copies the spell now (and answers the
     * new-target prompt that comes with it), and the offer then continues with the next opponent, or with
     * the controller's copies once every opponent has decided, after those prompts have been answered.
     */
    public void completeChoice(GameData gameData, PendingMayAbility ability,
                               TemptingOfferCopySpellEffect effect, boolean accepted) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        int controllerCopies = effect.controllerCopies();
        if (accepted && entry != null && effect.spellSnapshot() != null) {
            copyFor(gameData, entry, effect.spellSnapshot(), ability.controllerId());
            controllerCopies++;
        }

        List<UUID> remaining = new ArrayList<>(effect.remainingOpponentIds());
        remaining.remove(ability.controllerId());
        remaining.removeIf(id -> !gameData.playerIds.contains(id));
        if (entry != null) {
            entry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, List.of(
                    new TemptingOfferCopySpellEffect(effect.spellSnapshot(), List.copyOf(remaining),
                            effect.abilityControllerId(), controllerCopies)));
        }
    }

    private void copyFor(GameData gameData, StackEntry sourceEntry,
                         StackEntry spellSnapshot, UUID controllerId) {
        if (controllerId == null) {
            return;
        }
        copySpellHandler.resolve(gameData, sourceEntry,
                new CopyControllerCastSpellEffect(spellSnapshot, controllerId));
    }

    private StackEntry findTargetSpell(GameData gameData, UUID targetId) {
        if (targetId == null) {
            return null;
        }
        return gameData.stack.stream()
                .filter(stackEntry -> stackEntry.isIdentifiedBy(targetId))
                .findFirst()
                .orElse(null);
    }
}
