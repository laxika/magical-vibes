package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CopyImprintedCardAndMayCastCopyEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileNormalCostCopySupport;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Accept/decline half of {@link CopyImprintedCardAndMayCastCopyEffect}. A declined copy is removed from the exile zone
 * it was parked in, since a copy of a card outside the stack or battlefield ceases to exist (CR 707.10a). Both paths
 * ask {@link com.github.laxika.magicalvibes.service.cast.CastingPermissionService#canCastDuringResolution(
 * com.github.laxika.magicalvibes.model.GameData, java.util.UUID, com.github.laxika.magicalvibes.model.Card,
 * com.github.laxika.magicalvibes.model.Zone)} first, so a copy keeps its own "cast this spell only during
 * ..." restriction and a casting prohibition stops it (CR 601.3). An accepted
 * copy of an imprinted card is cast for free through the free-cast queue; a copy of a card a card subject named is cast
 * as part of the resolution through the cast session ({@link ExileNormalCostCopySupport#castCopyThroughSession}),
 * with the effect's cast options (split halves, a modal spell's mode, a modal double-faced card's face and X when its
 * costs are paid, an alternative mana cost paid instead of its own, the life loss and the "if you do" rider after the
 * cast).
 */
@Component
@RequiredArgsConstructor
public class CopyImprintedCardAndMayCastCopyHandler implements MayEffectHandlerBean {

    private final GameLogService gameLogService;
    private final InputCompletionService inputCompletionService;
    private final ExileNormalCostCopySupport exileNormalCostCopySupport;
    @Autowired
    @Lazy
    private ExileFreeCastQueueSupport exileFreeCastQueueSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CopyImprintedCardAndMayCastCopyEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        Card copy = ability.sourceCard();
        CopyImprintedCardAndMayCastCopyEffect effect = copyEffect(ability);

        if (!accepted) {
            gameData.removeFromExile(copy.getId());
            gameLogService.append(gameData,
                    GameLog.textCardText(player.getUsername() + " declines to cast the copy of ", copy, "."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (effect.cards() == null) {
            exileFreeCastQueueSupport.queueCopiesForFreeCast(gameData, player.getId(), List.of(copy.getId()));
            return;
        }

        ExiledCardEntry exiledEntry = gameData.findExiledCard(copy.getId());
        if (exiledEntry == null || copy.hasType(CardType.LAND)) {
            gameData.removeFromExile(copy.getId());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        // The copy is cast as part of the resolution through the cast session, "if you do" following its cast.
        String price = effect.alternativeManaCost() != null ? effect.alternativeManaCost()
                : effect.withoutPayingManaCost() ? "{0}" : null;
        exileNormalCostCopySupport.castCopyThroughSession(gameData, player, copy,
                GameData.ResolutionCastFollowUp.afterCast(effect.afterSuccessfulCastEffect(),
                        ability.sourcePermanentId(), effect.lifeLossOnCast()),
                price, " can't be cast and ceases to exist.");
    }

    private static CopyImprintedCardAndMayCastCopyEffect copyEffect(PendingMayAbility ability) {
        return ability.effects().stream()
                .filter(CopyImprintedCardAndMayCastCopyEffect.class::isInstance)
                .map(CopyImprintedCardAndMayCastCopyEffect.class::cast)
                .findFirst()
                .orElseThrow();
    }
}
