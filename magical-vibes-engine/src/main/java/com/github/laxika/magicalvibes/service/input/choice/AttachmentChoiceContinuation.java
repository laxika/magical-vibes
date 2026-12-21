package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.AttachAnyNumberOfControlledEquipmentToTargetCreatureEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseEquipmentToUnattachEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.InventoryManagementEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ReturnAurasAttachedToDyingCreatureAndAttachEquipmentEffectHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The Auras and Equipment chosen to move: the Equipment attached to the targeted creature; the Auras and Equipment
 * Inventory Management reattaches one at a time, a creature asked for each; the captured Auras and Equipment moved
 * onto a death trigger's target, the Equipment asked next when Auras were offered; and the Equipment unattached from
 * a creature its controller controls. Each checks state-based actions first and ends with
 * {@link Epilogue#SBA_MAY_THEN_AUTO_PASS} — even when the answer asked a next choice, as before — except the
 * unattachment, which ends keeping the priority passes. Inventory Management's answer ends here exactly once: its
 * handler leaves the ending to this continuation.
 */
@Component
@RequiredArgsConstructor
public class AttachmentChoiceContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final AttachAnyNumberOfControlledEquipmentToTargetCreatureEffectHandler attachEquipmentHandler;
    private final InventoryManagementEffectHandler inventoryManagementEffectHandler;
    private final ReturnAurasAttachedToDyingCreatureAndAttachEquipmentEffectHandler returnAurasHandler;
    private final ChooseEquipmentToUnattachEffectHandler chooseEquipmentToUnattachEffectHandler;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.AttachAnyNumberOfControlledEquipmentToTargetCreature.class,
                MultiPermanentChoiceContext.InventoryManagementAttachmentSelection.class,
                MultiPermanentChoiceContext.ReturnAurasAndAttachEquipmentToTargetCreature.class,
                MultiPermanentChoiceContext.UnattachEquipmentFromControlledCreature.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        UUID playerId = player.getId();
        switch (context) {
            case MultiPermanentChoiceContext.AttachAnyNumberOfControlledEquipmentToTargetCreature ctx ->
                    attachEquipmentHandler.completeChoice(gameData, playerId, permanentIds, ctx);
            case MultiPermanentChoiceContext.InventoryManagementAttachmentSelection ignored ->
                    inventoryManagementEffectHandler.completeAttachmentSelection(gameData, playerId, permanentIds);
            case MultiPermanentChoiceContext.ReturnAurasAndAttachEquipmentToTargetCreature ctx ->
                    returnAurasHandler.completeChoice(gameData, playerId, permanentIds, ctx);
            case MultiPermanentChoiceContext.UnattachEquipmentFromControlledCreature ctx -> {
                chooseEquipmentToUnattachEffectHandler.completeChoice(gameData, permanentIds, ctx);
                return Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            default -> throw new IllegalStateException("Not an attachment choice: " + context);
        }
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }
}
