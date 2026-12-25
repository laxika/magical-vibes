package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ParkedTokenCopyCreation;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PendingTokenCreationReplacement;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfChosenCreatureEffect;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.EsixFractalBloomEffect;
import com.github.laxika.magicalvibes.model.effect.FirstTokenCreationCopiesAttachedPermanentEffect;
import com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent;
import com.github.laxika.magicalvibes.model.rules.EntryHistory;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * The "first time you would create one or more tokens" replacements, shared by the token-creating effects that
 * offer them: Esix, Fractal Bloom's, and {@link FirstTokenCreationCopiesAttachedPermanentEffect} (Mirrormind Crown,
 * Moonlit Meditation).
 */
@Component
@RequiredArgsConstructor
public class EsixTokenReplacementSupport {

    private final GameQueryService gameQueryService;

    public boolean isAvailable(GameData gameData, UUID controllerId) {
        return availableEsix(gameData, controllerId) != null;
    }

    /**
     * Offers the replacement for {@code amount} tokens if an unused Esix is available, parking the
     * original creation in {@code pendingTokenCreationReplacement} for the re-run of the resolving effect.
     *
     * @return {@code true} when the optional replacement was offered and the caller must stop resolving
     */
    public boolean offer(GameData gameData, UUID controllerId, int amount, int power, int toughness) {
        Permanent esix = availableEsix(gameData, controllerId);
        if (esix == null) {
            return false;
        }
        gameData.pendingTokenCreationReplacement = esixReplacement(gameData, esix, controllerId, amount, power,
                toughness);
        gameData.resolvingMayEffectFromStack = true;
        gameData.pendingMayAbilities.addFirst(esixQuestion(gameData, esix, controllerId, amount));
        return true;
    }

    /**
     * Whether an Aura or Equipment of {@code controllerId}'s with {@link FirstTokenCreationCopiesAttachedPermanentEffect}
     * could replace their next token creation (Mirrormind Crown, Moonlit Meditation).
     */
    public boolean isAttachedCopyAvailable(GameData gameData, UUID controllerId) {
        return availableAttachedCopy(gameData, controllerId) != null;
    }

    /**
     * Offers the replacement of {@link FirstTokenCreationCopiesAttachedPermanentEffect} for {@code amount} tokens if
     * one of {@code controllerId}'s Auras or Equipment has it, still has its abilities (CR 613.1f), is attached, has not
     * offered it this turn and the controller has not created tokens yet this turn, parking the original creation in
     * {@code pendingTokenCreationReplacement} for the re-run of the resolving effect.
     *
     * @return {@code true} when the optional replacement was offered and the caller must stop resolving
     */
    public boolean offerAttachedCopy(GameData gameData, UUID controllerId, int amount, int power, int toughness) {
        Permanent source = availableAttachedCopy(gameData, controllerId);
        if (source == null) {
            return false;
        }
        gameData.pendingTokenCreationReplacement = attachedCopyReplacement(gameData, source, controllerId, amount,
                power, toughness);
        gameData.resolvingMayEffectFromStack = true;
        gameData.pendingMayAbilities.addFirst(attachedCopyQuestion(gameData, source, controllerId, amount));
        return true;
    }

    /**
     * Offers {@code creatorId}'s first-token-creation replacement for {@code creation}, a token-copy creation of
     * {@code amount} tokens about to happen: one of their Auras or Equipment with
     * {@link FirstTokenCreationCopiesAttachedPermanentEffect}, else an unused Esix. The creation is parked in
     * {@code parkedTokenCopyCreation} with the question, which is asked next; its answer finishes the creation instead
     * of resolving the creating effect again.
     *
     * @return {@code true} when a replacement was offered and the creation must wait for the answer
     */
    public boolean parkCreation(GameData gameData, UUID creatorId, int amount, TokenCreationEvent creation) {
        PendingTokenCreationReplacement replacement;
        PendingMayAbility question;
        Permanent attachedCopy = availableAttachedCopy(gameData, creatorId);
        if (attachedCopy != null) {
            replacement = attachedCopyReplacement(gameData, attachedCopy, creatorId, amount, 0, 0);
            question = attachedCopyQuestion(gameData, attachedCopy, creatorId, amount);
        } else {
            Permanent esix = availableEsix(gameData, creatorId);
            if (esix == null) {
                return false;
            }
            replacement = esixReplacement(gameData, esix, creatorId, amount, 0, 0);
            question = esixQuestion(gameData, esix, creatorId, amount);
        }
        gameData.parkedTokenCopyCreation = new ParkedTokenCopyCreation(replacement, question, creation);
        gameData.pendingMayAbilities.addFirst(question);
        return true;
    }

    private static PendingTokenCreationReplacement esixReplacement(GameData gameData, Permanent esix, UUID controllerId,
                                                                   int amount, int power, int toughness) {
        return markUsed(gameData, esix, new PendingTokenCreationReplacement(
                esix.getId(), amount, power, toughness, true, controllerId));
    }

    private static PendingMayAbility esixQuestion(GameData gameData, Permanent esix, UUID controllerId, int amount) {
        return new PendingMayAbility(
                esix.getCard(),
                controllerId,
                List.of(new CreateTokenCopyOfChosenCreatureEffect(amount, esix.getId())),
                GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, esix))
                        .text(" — You may instead choose a creature other than Esix and create that many tokens"
                                + " that are copies of it.")
                        .build());
    }

    private static PendingTokenCreationReplacement attachedCopyReplacement(GameData gameData, Permanent source,
                                                                           UUID controllerId, int amount, int power,
                                                                           int toughness) {
        return markUsed(gameData, source, new PendingTokenCreationReplacement(
                source.getId(), amount, power, toughness, false, controllerId));
    }

    private PendingMayAbility attachedCopyQuestion(GameData gameData, Permanent source, UUID controllerId,
                                                   int amount) {
        Permanent attached = gameQueryService.findPermanentById(gameData, source.getAttachedTo());
        return new PendingMayAbility(
                source.getCard(),
                controllerId,
                List.of(new CreateTokenCopyOfTargetPermanentEffect(new Fixed(amount)).ofNamed(attached.getId())),
                GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, source))
                        .text(" — You may instead create that many tokens that are copies of ")
                        .ref(FaceDownVisibility.ref(gameData, attached))
                        .text(".")
                        .build());
    }

    /** The replacement is offered once each turn, whatever the answer: its source is marked used this turn. */
    private static PendingTokenCreationReplacement markUsed(GameData gameData, Permanent source,
                                                            PendingTokenCreationReplacement replacement) {
        gameData.turnRecords.tokenCreationReplacementsUsed.add(source.getId());
        return replacement;
    }

    private Permanent availableAttachedCopy(GameData gameData, UUID controllerId) {
        if (EntryHistory.createdToken(gameData.turnHistory(), controllerId)) {
            return null;
        }
        for (var active : gameQueryService.activeStaticEffects(gameData, controllerId,
                FirstTokenCreationCopiesAttachedPermanentEffect.class)) {
            Permanent source = active.source();
            if (!gameData.turnRecords.tokenCreationReplacementsUsed.contains(source.getId())
                    && source.getAttachedTo() != null
                    && gameQueryService.findPermanentById(gameData, source.getAttachedTo()) != null) {
                return source;
            }
        }
        return null;
    }

    private Permanent availableEsix(GameData gameData, UUID controllerId) {
        if (!controllerId.equals(gameData.activePlayerId)
                || EntryHistory.createdToken(gameData.turnHistory(), controllerId)) {
            return null;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) {
            return null;
        }
        for (Permanent permanent : battlefield) {
            if (gameData.turnRecords.tokenCreationReplacementsUsed.contains(permanent.getId())
                    || gameData.losesAllAbilitiesByEffect(permanent)
                    || gameData.removesOwnStaticAbility(permanent.getId(), EsixFractalBloomEffect.class)
                    || permanent.getCard().getStaticEffects().stream()
                    .noneMatch(EsixFractalBloomEffect.class::isInstance)) {
                continue;
            }
            boolean hasOtherCreature = gameData.orderedPlayerIds.stream()
                    .flatMap(playerId -> gameData.playerBattlefields
                            .getOrDefault(playerId, List.of()).stream())
                    .anyMatch(candidate -> !candidate.getId().equals(permanent.getId())
                            && gameQueryService.isCreature(gameData, candidate));
            if (hasOtherCreature) {
                return permanent;
            }
        }
        return null;
    }
}
