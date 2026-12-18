package com.github.laxika.magicalvibes.service.paradigm;

import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Casts an exiled Paradigm copy without paying its mana cost (timing restrictions ignored per
 * paradigm reminder text for copies cast at the beginning of the first main phase).
 */
@Slf4j
@Component
public class ParadigmCastSupport {

    private final InputCompletionService inputCompletionService;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.ExileNormalCostCopySupport
            exileNormalCostCopySupport;

    // @Lazy breaks cycle: ParadigmCastSupport → InputCompletionService → TurnProgressionService →
    // StepTriggerService → ParadigmService → ParadigmCastSupport.
    public ParadigmCastSupport(@Lazy InputCompletionService inputCompletionService) {
        this.inputCompletionService = inputCompletionService;
    }

    /**
     * Casts the paradigm copy {@code exileCardId}, in exile, without paying its mana cost (CR 702.192a, 707.12)
     * through the cast session, every step asked of its caster as it is cast while the delayed trigger resolves
     * (CR 608.2g); a copy that can't be cast, or isn't, ceases to exist (CR 707.10a).
     */
    public void castFromExileWithoutPaying(GameData gameData, Player player, UUID exileCardId) {
        ExiledCardEntry exiledEntry = gameData.findExiledCard(exileCardId);
        if (exiledEntry == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        exileNormalCostCopySupport.castCopyThroughSession(gameData, player, exiledEntry.card(),
                GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST, "{0}", " cannot be cast from exile.");
    }
}
