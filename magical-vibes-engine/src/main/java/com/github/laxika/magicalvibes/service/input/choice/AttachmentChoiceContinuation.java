package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.InventoryManagementEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ReturnAurasAttachedToDyingCreatureAndAttachEquipmentEffectHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The Auras and Equipment chosen to move: those Inventory Management reattaches one at a time, a creature asked for
 * each, and the captured ones moved onto a death trigger's target, the Equipment asked next when Auras were offered.
 * Each ends with {@link Epilogue#FINISH}, which stops at a next choice the answer asked. Inventory Management's answer
 * ends here exactly once: its handler leaves the ending to this continuation.
 */
@Component
@RequiredArgsConstructor
public class AttachmentChoiceContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final InventoryManagementEffectHandler inventoryManagementEffectHandler;
    private final ReturnAurasAttachedToDyingCreatureAndAttachEquipmentEffectHandler returnAurasHandler;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.InventoryManagementAttachmentSelection.class,
                MultiPermanentChoiceContext.ReturnAurasAndAttachEquipmentToTargetCreature.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        UUID playerId = player.getId();
        switch (context) {
            case MultiPermanentChoiceContext.InventoryManagementAttachmentSelection ignored ->
                    inventoryManagementEffectHandler.completeAttachmentSelection(gameData, playerId, permanentIds);
            case MultiPermanentChoiceContext.ReturnAurasAndAttachEquipmentToTargetCreature ctx ->
                    returnAurasHandler.completeChoice(gameData, playerId, permanentIds, ctx);
            default -> throw new IllegalStateException("Not an attachment choice: " + context);
        }
        return Epilogue.FINISH;
    }
}
