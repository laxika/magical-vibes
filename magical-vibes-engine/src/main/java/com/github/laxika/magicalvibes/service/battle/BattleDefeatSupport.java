package com.github.laxika.magicalvibes.service.battle;

import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.model.IfNotCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.BattleDefeatedExileAndCastTransformedEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityRequest;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Siege battle defeat: when the last defense counter is removed, the Siege's intrinsic triggered ability (CR 310.12b)
 * exiles the battle and casts it transformed.
 */
@Slf4j
@Component
public class BattleDefeatSupport {

    /**
     * A Siege's intrinsic ability, "When the last defense counter is removed from this permanent, exile it, then you may
     * cast it transformed without paying its mana cost" (CR 310.12b).
     */
    private static final TriggeredAbility SIEGE_DEFEAT_ABILITY = new TriggeredAbility(
            Triggers.youRemoveLastCounterFromThis(CounterType.DEFENSE), new BattleDefeatedExileAndCastTransformedEffect());

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final TriggeredAbilityStackService triggeredAbilityStackService;
    private final CastSessionService castSessionService;
    private final CastingPermissionService castingPermissionService;

    public BattleDefeatSupport(GameQueryService gameQueryService,
                               GameLogService gameLogService,
                               PermanentRemovalService permanentRemovalService,
                               @Lazy TriggeredAbilityStackService triggeredAbilityStackService,
                               @Lazy CastSessionService castSessionService,
                               @Lazy CastingPermissionService castingPermissionService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.permanentRemovalService = permanentRemovalService;
        this.triggeredAbilityStackService = triggeredAbilityStackService;
        this.castSessionService = castSessionService;
        this.castingPermissionService = castingPermissionService;
    }
    /**
     * Called once a removal of defense counters from {@code battle} is complete ({@code CounterTriggers}). If it has
     * no defense counters left and is a Siege, queues its defeat trigger unless one is already on the stack. A Siege
     * that has lost all its abilities has lost this intrinsic triggered ability too (CR 113.10, the Siege rulings), so
     * nothing triggers and the state-based action puts it into its owner's graveyard (CR 704.5v).
     */
    public void checkAfterDefenseRemoved(GameData gameData, Permanent battle) {
        if (battle == null || battle.getCounterCount(CounterType.DEFENSE) > 0) {
            return;
        }
        if (!gameQueryService.isBattle(gameData, battle)) {
            return;
        }
        if (gameQueryService.hasLostAllAbilities(gameData, battle)) {
            return;
        }
        Card card = battle.getOriginalCard() != null ? battle.getOriginalCard() : battle.getCard();
        boolean isSiege = card.getSubtypes().contains(CardSubtype.SIEGE)
                || battle.getCard().getSubtypes().contains(CardSubtype.SIEGE);
        if (!isSiege) {
            return;
        }
        if (hasDefeatTriggerOnStack(gameData, battle.getId())) {
            return;
        }

        UUID controllerId = gameQueryService.findPermanentController(gameData, battle.getId());
        if (controllerId == null) {
            return;
        }

        boolean triggered = triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(
                SIEGE_DEFEAT_ABILITY, card, battle, controllerId,
                card.getName() + " — When this battle is defeated, exile it, then cast it transformed.",
                ConditionContext.forPermanent(battle, controllerId), entry -> { }));
        if (!triggered) {
            return;
        }
        gameData.priorityPassedBy.clear();

        gameLogService.append(gameData, GameLog.cardThen(card, " is defeated."));
        log.info("Game {} - Battle {} defeated; defeat trigger queued", gameData.id, card.getName());
    }

    /**
     * Whether the Siege {@code battlePermanentId} is the source of a defeat trigger that has triggered but not yet left
     * the stack (CR 704.5v): on the stack, or still waiting to be put on it
     * ({@link GameData#triggeredAbilitiesAwaitingStack}).
     */
    public boolean hasDefeatTriggerOnStack(GameData gameData, UUID battlePermanentId) {
        return gameData.stack.stream().anyMatch(e -> isDefeatTriggerOf(e, battlePermanentId))
                || gameData.triggeredAbilitiesAwaitingStack().stream()
                        .anyMatch(e -> isDefeatTriggerOf(e, battlePermanentId));
    }

    private static boolean isDefeatTriggerOf(StackEntry entry, UUID battlePermanentId) {
        return entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                && battlePermanentId.equals(entry.getSourcePermanentId())
                && entry.getEffectsToResolve() != null
                && entry.getEffectsToResolve().stream()
                .anyMatch(BattleDefeatedExileAndCastTransformedEffect.class::isInstance);
    }

    /**
     * Exiles a defeated battle, then queues the optional cast of its back face (CR 310.12b).
     */
    public void resolveDefeat(GameData gameData, StackEntry entry) {
        UUID sourceId = entry.getSourcePermanentId();
        Permanent battle = sourceId != null ? gameQueryService.findPermanentById(gameData, sourceId) : null;
        if (battle == null) {
            gameLogService.append(gameData, GameLog.text(entry.getDescription() + " fizzles (battle gone)."));
            return;
        }

        Card frontCard = battle.getOriginalCard() != null ? battle.getOriginalCard() : battle.getCard();
        Card backFace = frontCard.getBackFaceCard();
        UUID controllerId = entry.getControllerId();

        permanentRemovalService.removePermanentToExile(gameData, battle);
        gameLogService.append(gameData, GameLog.cardThen(frontCard, " is exiled (defeated)."));

        ExiledCardEntry exiled = gameData.findExiledCard(frontCard.getId());
        if (exiled == null) {
            log.warn("Game {} - Defeated battle {} not found in exile after removal", gameData.id, frontCard.getName());
            return;
        }

        Card announced = backFace != null ? backFace : frontCard;
        gameData.pendingMayAbilities.add(new PendingMayAbility(
                frontCard,
                controllerId,
                List.of(new BattleDefeatedExileAndCastTransformedEffect()),
                GameText.builder()
                        .text("Cast ")
                        .ref(FaceDownVisibility.ref(gameData, announced))
                        .text(" transformed without paying its mana cost?")
                        .build(),
                frontCard.getId(),
                null, null, 0, 0, null, null, null, null, null, null, 0));
    }

    /**
     * Casts a defeated battle that is still in exile, transformed and without paying its mana cost, when its
     * controller accepts the optional cast (CR 310.12b): through the cast session, with its back face up (CR 712.8a), so
     * a restriction on casting from exile (Drannith Magistrate) or any other "can't cast" stops it (CR 601.3), its
     * additional costs and cost increases are paid (CR 601.2f), its targets are chosen, and it is cast from exile. A
     * card that can't be cast stays in exile (CR 310.12b says "you may").
     *
     * @return whether the cast began; it then ends through the input epilogue, otherwise the caller ends the flow
     */
    public boolean castExiledBattleTransformed(GameData gameData, Player player, Card frontCard) {
        if (gameData.findExiledCard(frontCard.getId()) == null) {
            return false;
        }
        Card backFace = frontCard.getBackFaceCard();
        if (backFace == null) {
            gameLogService.append(gameData, GameLog.cardThen(frontCard, " has no back face to cast and stays exiled."));
            return false;
        }
        Card castCharacteristics = frontCard.createRuntimeCopyWithFace(backFace);
        castCharacteristics.freeze();
        if (!castingPermissionService.canCastDuringResolution(gameData, player.getId(), castCharacteristics,
                        gameData.exileCastZone(castCharacteristics.getId()))) {
            gameLogService.append(gameData, GameLog.cardThen(backFace, " can't be cast right now and stays exiled."));
            return false;
        }
        log.info("Game {} - {} casts defeated battle {} transformed", gameData.id, player.getUsername(),
                frontCard.getName());
        ExiledCardEntry exiled = gameData.findExiledCard(frontCard.getId());
        castSessionService.castDuringResolution(gameData, player, frontCard.getId(), new CastSource.ResolutionCast(
                false, false, GameData.ResolutionCastFollowUp.notCastTo(
                        IfNotCast.STAYS_EXILED, exiled.ownerId(), null),
                Set.of(SpellFace.TRANSFORMED)).forGeneric(0));
        return true;
    }

}
