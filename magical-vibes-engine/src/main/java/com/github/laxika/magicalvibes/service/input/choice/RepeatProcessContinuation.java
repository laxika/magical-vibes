package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.YesNoContext;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.AdNauseamSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileTopCardMayPutPermanentSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ForbiddenRitualEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.GraveyardReturnSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LimDulsVaultSupport;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * "Repeat this process": "yes" does it once more, which asks again while it can go on, and "no" ends it. A life loss or
 * payment that starts the repeat may make a Lich's Duel Mastery be sacrificed, so the death replacements that meets are
 * asked about before anything changes (CR 616.1).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RepeatProcessContinuation implements YesNoChoiceContinuation<YesNoContext> {

    private final AdNauseamSupport adNauseamSupport;
    private final ForbiddenRitualEffectHandler forbiddenRitualEffectHandler;
    private final ExileTopCardMayPutPermanentSupport exileTopCardMayPutPermanentSupport;
    private final GraveyardReturnSupport graveyardReturnSupport;
    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    private final AuraAttachmentService auraAttachmentService;
    private final LimDulsVaultSupport limDulsVaultSupport;
    private final LifeSupport lifeSupport;
    private final GameLogService gameLogService;

    @Override
    public Set<Class<? extends YesNoContext>> contextTypes() {
        return Set.of(YesNoContext.RevealNextCardForLife.class, YesNoContext.SacrificeAgain.class,
                YesNoContext.PutExiledPermanentOntoBattlefield.class, YesNoContext.PayLifeToLookAtMore.class);
    }

    @Override
    public boolean killsBeforeChangingAnything(YesNoContext context, Boolean accepted) {
        return accepted && (context instanceof YesNoContext.RevealNextCardForLife
                || context instanceof YesNoContext.PayLifeToLookAtMore);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, YesNoContext context, Boolean accepted) {
        boolean askedAgain = switch (context) {
            case YesNoContext.RevealNextCardForLife reveal ->
                    revealNextCard(gameData, player, reveal.sourceName(), accepted);
            case YesNoContext.SacrificeAgain sacrifice -> {
                sacrificeAgain(gameData, player, sacrifice.sourceName(), accepted);
                yield false;
            }
            case YesNoContext.PutExiledPermanentOntoBattlefield put ->
                    putOntoBattlefield(gameData, player, put, accepted);
            case YesNoContext.PayLifeToLookAtMore look -> {
                payLifeToLookAtMore(gameData, player, look.lookedAt(), accepted);
                yield true;
            }
            default -> throw new IllegalStateException("Not a repeated process: " + context);
        };
        return askedAgain ? Epilogue.NEXT_PROMPT : Epilogue.FINISH;
    }

    private boolean revealNextCard(GameData gameData, Player player, String sourceName, boolean accepted) {
        if (!accepted) {
            gameLogService.append(gameData, GameLog.text(
                    player.getUsername() + " stops revealing cards (" + sourceName + ")."));
            return false;
        }
        adNauseamSupport.revealTopCardAndLoseLife(gameData, player.getId(), sourceName);
        return adNauseamSupport.beginRepeatPromptIfPossible(gameData, player.getId(), sourceName);
    }

    /**
     * The question parked the resolution past the effect. Going on at the effect starts the next sacrifice as the
     * resolution step, which asks a lone permanent's CR 616.1 question before it leaves, and the penalty choices it
     * starts re-enter the effect from there.
     */
    private void sacrificeAgain(GameData gameData, Player player, String sourceName, boolean accepted) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        if (accepted && entry != null) {
            gameData.pendingEffectResolutionIndex = entry.getResolvingEffectIndex();
            gameData.forbiddenRitual.repeatAccepted = true;
            return;
        }
        if (!accepted) {
            gameLogService.append(gameData, GameLog.text(
                    player.getUsername() + " stops repeating (" + sourceName + ")."));
        }
        forbiddenRitualEffectHandler.finish(gameData, gameData.forbiddenRitual);
    }

    private boolean putOntoBattlefield(GameData gameData, Player player,
                                       YesNoContext.PutExiledPermanentOntoBattlefield put, boolean accepted) {
        ExiledCardEntry exiled = gameData.findExiledCard(put.cardId());
        if (!accepted) {
            if (exiled != null) {
                gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " leaves ", exiled.card(),
                        " in exile (" + put.sourceName() + ")."));
            }
            return false;
        }
        if (exiled != null) {
            Card card = exiled.card();
            if (auraAttachmentService.hasNothingToEnchant(gameData, card, player.getId())) {
                gameLogService.append(gameData, GameLog.cardThen(card,
                        " can't enchant anything and stays in exile (" + put.sourceName() + ")."));
                return false;
            }
            if (card.isAura() && !card.isEnchantZone()) {
                // CR 303.4f: the Aura's controller chooses what it enchants as it enters; the batch asks for
                // the host when there is more than one and then places the Aura.
                battlefieldEntryBatchSupport.begin(gameData, List.of(new BattlefieldEntryCard(
                        player.getId(), player.getId(), card, Zone.EXILE, null)));
            } else {
                gameData.removeFromExile(card.getId());
                graveyardReturnSupport.putCardOntoBattlefieldFromExile(gameData, player.getId(), card);
            }
            log.info("Game {} - {} puts {} onto the battlefield via {}",
                    gameData.id, player.getUsername(), card.getName(), put.sourceName());
        }
        return exileTopCardMayPutPermanentSupport.exileTopCardAndPromptIfPermanent(
                gameData, player.getId(), put.sourceName());
    }

    private void payLifeToLookAtMore(GameData gameData, Player player, List<Card> lookedAt, boolean accepted) {
        if (accepted) {
            lifeSupport.applyLifePayment(gameData, player.getId(), 1, "Lim-Dûl's Vault");
        } else {
            gameLogService.append(gameData, GameLog.text(player.getUsername() + " stops looking (Lim-Dûl's Vault)."));
        }
        limDulsVaultSupport.beginOrder(gameData, player.getId(), lookedAt, accepted);
    }
}
