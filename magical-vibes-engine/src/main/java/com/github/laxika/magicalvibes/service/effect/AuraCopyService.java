package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentCopierService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Makes the permanent an Aura is attached to a copy of the creature card that Aura's ability exiled. The copy follows
 * the layer-1 model documented in {@code agent-docs/LAYER_SYSTEM.md}: a card swap through
 * {@link PermanentCopierService} applied before the layer pass, recorded as a
 * {@link com.github.laxika.magicalvibes.model.effect.ResolvedCopyEffect} floating effect whose end the duration clock
 * undoes (the newest copy effect left applies again, CR 613.7).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuraCopyService {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentCopierService permanentCopierService;

    /**
     * Makes {@code attached} a copy of {@code exiledCreature} for {@code duration}: while the Equipment or Aura stays
     * attached as a static ability or rule keeps it ({@code WHILE_ATTACHED}), or "for as long as this Equipment remains
     * attached to it" from a resolution ({@code WHILE_REMAINS_ATTACHED}).
     */
    public void applyExiledCreatureCopy(GameData gameData, Permanent equipment, Permanent attached,
                                         Card exiledCreature, Duration duration) {
        Card originalCard = attached.getCard();
        Card preCopyCard = PermanentCopierService.preCopyCard(gameData, attached);
        permanentCopierService.applyCloneCopy(attached, exiledCreature, null, null, java.util.Set.of());
        beginCopy(gameData, equipment, attached, preCopyCard, duration);
        gameLogService.append(gameData,
                GameLog.cardThen(originalCard, " becomes a copy of " + exiledCreature.getName() + "."));
        log.info("Game {} - {} becomes a copy of {} ({})", gameData.id, originalCard.getName(),
                exiledCreature.getName(), equipment.getCard().getName());
    }

    /**
     * Records the copy just applied to {@code affected} as a layer-1 floating effect of {@code source} for
     * {@code duration}; as it ends, the duration clock has the newest copy effect left apply again, or the card shown
     * before them all (CR 613.7).
     */
    private void beginCopy(GameData gameData, Permanent source, Permanent affected, Card preCopyCard,
                           Duration duration) {
        PermanentCopierService.beginCopy(gameData, FaceDownVisibility.ref(gameData, source).renderPublic(),
                source.getId(),
                gameQueryService.findPermanentController(gameData, source.getId()), affected, preCopyCard, duration);
    }
}
