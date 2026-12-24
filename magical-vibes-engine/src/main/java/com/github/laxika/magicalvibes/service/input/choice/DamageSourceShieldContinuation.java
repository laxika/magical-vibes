package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CreatureDamageRedirectShield;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.PlayerSourceDamagePrevention;
import com.github.laxika.magicalvibes.model.PlayerSourceNextDamageShield;
import com.github.laxika.magicalvibes.model.SourceNextDamageToAnyTargetShield;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TargetSourceDamagePreventionShield;
import com.github.laxika.magicalvibes.model.TargetSpellDamagePreventionShield;
import com.github.laxika.magicalvibes.model.effect.Duration;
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
        return Set.of(PermanentChoiceContext.PreventDamageSourceChoice.class,
                PermanentChoiceContext.RedirectCreatureDamageSourceChoice.class,
                PermanentChoiceContext.PreventDamageToTargetFromSourceChoice.class,
                PermanentChoiceContext.PreventNextDamageFromSourceChoice.class,
                PermanentChoiceContext.PreventNextCombatDamageFromUnblockedCreatureChoice.class,
                PermanentChoiceContext.PreventNextDamageFromSourceToAnyTargetChoice.class,
                PermanentChoiceContext.PreventNextDamageFromSourceToPermanentChoice.class,
                PermanentChoiceContext.PreventNextDamageFromSourceToYouAndYourCreaturesChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext context, UUID sourceId) {
        if (chosenSource(gameData, context, sourceId) == null) {
            throw new IllegalStateException(context instanceof PermanentChoiceContext.RedirectCreatureDamageSourceChoice
                    ? "Chosen damage source no longer exists" : "Chosen source no longer exists");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID sourceId) {
        Card source = chosenSource(gameData, context, sourceId);
        switch (context) {
            case PermanentChoiceContext.PreventDamageSourceChoice ctx -> preventAll(gameData, sourceId, source, ctx);
            case PermanentChoiceContext.RedirectCreatureDamageSourceChoice ctx ->
                    redirect(gameData, sourceId, source, ctx);
            case PermanentChoiceContext.PreventDamageToTargetFromSourceChoice ctx ->
                    preventToTarget(gameData, sourceId, source, ctx);
            case PermanentChoiceContext.PreventNextDamageFromSourceChoice ctx ->
                    preventNext(gameData, sourceId, source, ctx);
            case PermanentChoiceContext.PreventNextCombatDamageFromUnblockedCreatureChoice ctx ->
                    preventNextUnblocked(gameData, sourceId, source, ctx);
            case PermanentChoiceContext.PreventNextDamageFromSourceToYouAndYourCreaturesChoice ctx ->
                    preventNextToYouAndYourCreatures(gameData, sourceId, source, ctx);
            case PermanentChoiceContext.PreventNextDamageFromSourceToPermanentChoice ctx ->
                    preventNextToPermanent(gameData, sourceId, source, ctx);
            case PermanentChoiceContext.PreventNextDamageFromSourceToAnyTargetChoice ctx ->
                    preventNextToAnyTarget(gameData, sourceId, source, ctx);
            default -> throw new IllegalStateException("Not a damage source shield choice: " + context);
        }
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    /**
     * The chosen source's card, or {@code null} when it can no longer be found; a "next damage from this source"
     * choice also finds a source whose damage another shield is still waiting for.
     */
    private Card chosenSource(GameData gameData, PermanentChoiceContext context, UUID sourceId) {
        Card card = damageSourceChoiceSupport.sourceCard(gameData, sourceId);
        if (card == null && context instanceof PermanentChoiceContext.PreventNextDamageFromSourceChoice) {
            card = gameData.waitingDamageSourceCard(sourceId);
        }
        return card;
    }

    private void preventAll(GameData gameData, UUID permanentId, Card chosenSource,
                            PermanentChoiceContext.PreventDamageSourceChoice preventSource) {
        UUID controllerId = preventSource.controllerId();
        String playerName = gameData.playerIdToName.get(controllerId);
        String sourceName = FaceDownVisibility.ref(gameData, chosenSource).renderPublic();

        if (preventSource.controllerOnly()) {
            gameData.addShield("", null, controllerId, controllerId,
                    new PlayerSourceDamagePrevention(Set.of(permanentId), preventSource.requiredColors(),
                            preventSource.gainLifeForBlackOrRedSource()),
                    Duration.UNTIL_END_OF_TURN);
            gameLogService.append(gameData, GameLog.textCardText("All damage ", chosenSource,
                    " would deal to " + playerName + " is prevented this turn."));
        } else {
            StackEntry chosenSpell = gameData.stack.stream()
                    .filter(candidate -> candidate.getEntryType() != StackEntryType.ACTIVATED_ABILITY
                            && candidate.getEntryType() != StackEntryType.TRIGGERED_ABILITY)
                    .filter(candidate -> candidate.isIdentifiedBy(permanentId))
                    .findFirst().orElse(null);
            gameData.addShield(new TargetSpellDamagePreventionShield(
                    chosenSpell != null ? chosenSpell.getCard().getId() : null, null,
                    chosenSpell == null ? permanentId : null, preventSource.requiredColors()));
            gameLogService.append(gameData, GameLog.textCardText("All damage ", chosenSource,
                    " would deal this turn is prevented."));
        }

        log.info("Game {} - {} chose {} as prevented damage source", gameData.id, playerName, sourceName);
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

    private void preventToTarget(GameData gameData, UUID permanentId, Card chosenSource,
                                 PermanentChoiceContext.PreventDamageToTargetFromSourceChoice ctx) {
        UUID targetId = ctx.targetId();
        gameData.addShield(ctx.cardName(), null, ctx.controllerId(), null, ctx.allDamage()
                ? TargetSourceDamagePreventionShield.allDamage(targetId, permanentId)
                : new TargetSourceDamagePreventionShield(targetId, permanentId, ctx.amount()),
                Duration.UNTIL_END_OF_TURN);

        Permanent targetPerm = gameQueryService.findPermanentById(gameData, targetId);
        GameText targetName = targetPerm != null
                ? GameText.of(FaceDownVisibility.ref(gameData, targetPerm))
                : GameText.plain(gameData.playerIdToName.getOrDefault(targetId, "unknown"));

        String preventionText = ctx.allDamage()
                ? "All damage "
                : "The next " + ctx.amount() + " damage ";
        gameLogService.append(gameData, GameLog.builder().text(preventionText).card(chosenSource)
                .text(" would deal to ").text(targetName).text(" this turn is prevented.").build());
        log.info("Game {} - Chose {} as damage source, preventing {} damage to {}",
                gameData.id, chosenSource.getName(), ctx.allDamage() ? "all" : "up to " + ctx.amount(), targetName);
    }

    private void preventNext(GameData gameData, UUID permanentId, Card chosenSource,
                             PermanentChoiceContext.PreventNextDamageFromSourceChoice ctx) {
        UUID controllerId = ctx.controllerId();
        boolean gainLife = ctx.gainLife();
        gameData.addShield(new PlayerSourceNextDamageShield(
                controllerId, permanentId, gainLife, false, false, ctx.exileFromLibrary(),
                ctx.damageSourceControllerCard(), ctx.preventHalfDamage(), ctx.drawCards(),
                findDamageSourceController(gameData, permanentId), ctx.requiredDamageColors(),
                false, false, false, ctx.requiredSourceFilter()));
        gameData.addWaitingDamageSource(permanentId, chosenSource);

        String playerName = gameData.playerIdToName.get(controllerId);
        GameText.ObjectRef source = FaceDownVisibility.ref(gameData, chosenSource);
        String rider;
        if (ctx.drawCards() && ctx.damageSourceControllerCard() != null) {
            rider = " and " + ctx.damageSourceControllerCard().getName()
                    + " deals that much damage to the source's controller, and " + playerName
                    + " draws that many cards.";
        } else if (ctx.drawCards()) {
            rider = " and " + playerName + " draws that many cards.";
        } else if (gainLife) {
            rider = " and " + playerName + " gains that much life.";
        } else if (ctx.exileFromLibrary()) {
            rider = " and " + playerName + " exiles that many cards from the top of their library.";
        } else if (ctx.damageSourceControllerCard() != null) {
            rider = " and " + ctx.damageSourceControllerCard().getName()
                    + " deals that much damage to the source's controller.";
        } else {
            rider = ".";
        }
        gameLogService.append(gameData, GameLog.builder().text("The next time ").ref(source)
                .text(" would deal damage to " + playerName + " this turn, " + (ctx.preventHalfDamage()
                        ? "half that damage, rounded down, is prevented."
                        : "it is prevented" + rider)).build());
        log.info("Game {} - {} chose {} as next-damage prevention source", gameData.id, playerName,
                source.renderPublic());
    }

    private void preventNextUnblocked(GameData gameData, UUID permanentId, Card chosenSource,
                                      PermanentChoiceContext.PreventNextCombatDamageFromUnblockedCreatureChoice ctx) {
        gameData.addShield(
                PlayerSourceNextDamageShield.nextUnblockedCombatDamageAllButOne(
                        ctx.controllerId(), permanentId));

        String playerName = gameData.playerIdToName.get(ctx.controllerId());
        gameLogService.append(gameData, GameLog.builder().text("The next time ")
                .ref(FaceDownVisibility.ref(gameData, chosenSource))
                .text(" is unblocked and would deal combat damage to " + playerName
                + " this turn, all but 1 of that damage is prevented.").build());
        log.info("Game {} - {} chose {} for Forcefield's combat-damage shield", gameData.id,
                playerName, chosenSource.getName());
    }

    private UUID findDamageSourceController(GameData gameData, UUID sourceId) {
        UUID permanentController = gameQueryService.findPermanentController(gameData, sourceId);
        if (permanentController != null) {
            return permanentController;
        }
        return gameData.stack.stream()
                .filter(entry -> sourceId.equals(entry.getSourcePermanentId())
                        || entry.getSourcePermanentSnapshot() != null
                        && sourceId.equals(entry.getSourcePermanentSnapshot().getId())
                        || entry.getEntryType() != StackEntryType.ACTIVATED_ABILITY
                        && entry.getEntryType() != StackEntryType.TRIGGERED_ABILITY
                        && entry.isIdentifiedBy(sourceId))
                .map(entry -> entry.getDamageSourceControllerId() != null
                        ? entry.getDamageSourceControllerId() : entry.getControllerId())
                .findFirst()
                .orElseGet(() -> {
                    GameData.CommandZoneObject object = gameData.findFaceUpCommandZoneObject(sourceId);
                    return object == null ? null : object.controllerId();
                });
    }

    private void preventNextToYouAndYourCreatures(
            GameData gameData, UUID permanentId, Card chosenSource,
            PermanentChoiceContext.PreventNextDamageFromSourceToYouAndYourCreaturesChoice ctx) {
        UUID controllerId = ctx.controllerId();
        gameData.addShield(
                new PlayerSourceNextDamageShield(controllerId, permanentId, true, true, true, false));

        String playerName = gameData.playerIdToName.get(controllerId);
        GameText.ObjectRef source = FaceDownVisibility.ref(gameData, chosenSource);
        gameLogService.append(gameData, GameLog.builder().text("The next time ").ref(source)
                .text(" would deal damage to " + playerName
                + " and/or creatures they control this turn, it is prevented.")
                .build());
        log.info("Game {} - {} chose {} as Shadowbane next-damage prevention source", gameData.id, playerName,
                source.renderPublic());
    }

    private void preventNextToPermanent(GameData gameData, UUID permanentId, Card chosenSource,
                                        PermanentChoiceContext.PreventNextDamageFromSourceToPermanentChoice ctx) {
        gameData.addShield(SourceNextDamageToAnyTargetShield.forRecipient(permanentId, ctx.protectedPermanentId()));

        Permanent protectedPermanent = gameQueryService.findPermanentById(gameData, ctx.protectedPermanentId());
        GameText protectedName = protectedPermanent != null
                ? GameText.of(FaceDownVisibility.ref(gameData, protectedPermanent))
                : GameText.plain("the enchanted creature");
        gameLogService.append(gameData, GameLog.builder().text("The next time ").card(chosenSource)
                .text(" would deal damage to ").text(protectedName).text(" this turn, that damage is prevented.")
                .build());
        log.info("Game {} - {} chose {} as next-damage-to-permanent prevention source", gameData.id,
                gameData.playerIdToName.get(ctx.controllerId()), chosenSource.getName());
    }

    private void preventNextToAnyTarget(GameData gameData, UUID permanentId, Card chosenSource,
                                        PermanentChoiceContext.PreventNextDamageFromSourceToAnyTargetChoice ctx) {
        gameData.addShield((ctx.damageRedSourceController()
                ? new SourceNextDamageToAnyTargetShield(permanentId, true, ctx.passageCard(), ctx.controllerId())
                : new SourceNextDamageToAnyTargetShield(permanentId))
                .withRequiredSourceFilter(ctx.requiredSourceFilter()));

        GameText.ObjectRef source = FaceDownVisibility.ref(gameData, chosenSource);
        gameLogService.append(gameData, GameLog.builder().text("The next time ").ref(source)
                .text(" would deal damage to any target this turn, it is prevented."
                        + (ctx.damageRedSourceController()
                        ? " If it is red, Honorable Passage deals that much damage to its controller." : ""))
                .build());
        log.info("Game {} - {} chose {} as next-damage-to-any-target prevention source", gameData.id,
                gameData.playerIdToName.get(ctx.controllerId()), source.renderPublic());
    }
}
