package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.replacement.DamageEvent;
import com.github.laxika.magicalvibes.model.replacement.DrawEvent;
import com.github.laxika.magicalvibes.model.replacement.DrawInstructionEvent;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.model.replacement.LandManaEvent;
import com.github.laxika.magicalvibes.model.replacement.LifeGainEvent;
import com.github.laxika.magicalvibes.model.replacement.MillEvent;
import com.github.laxika.magicalvibes.model.replacement.ReplacementEvent;
import com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent;
import com.github.laxika.magicalvibes.model.replacement.ZoneMoveEvent;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentControlSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.TokenCopySupport;
import com.github.laxika.magicalvibes.service.effect.replacement.mana.LandManaReplacementService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.replacement.ReplacementOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The affected player or controller picks which of several replacement and prevention effects applies next to an
 * event (CR 616.1). Damage continues in {@link DamageSupport} and a draw in {@link DrawService}; any other event goes on through
 * {@link ReplacementOrderService} and, once every effect is ordered, actually happens ({@link #finishEvent}).
 */
@Component
@RequiredArgsConstructor
public class ReplacementEffectOrderContinuation
        implements ListChoiceContinuation<ChoiceContext.ReplacementEffectOrder> {

    private final DamageSupport damageSupport;
    private final ReplacementOrderService replacementOrderService;
    private final LandManaReplacementService landManaReplacementService;
    private final ChosenManaContinuation chosenManaContinuation;
    private final ManaColorChoiceContinuation manaColorChoiceContinuation;
    private final LifeSupport lifeSupport;
    private final GraveyardService graveyardService;
    private final TokenCopySupport tokenCopySupport;
    private final PermanentControlSupport permanentControlSupport;
    private final ManaChoiceSupport manaChoiceSupport;
    private final DrawService drawService;

    @Override
    public Set<Class<? extends ChoiceContext.ReplacementEffectOrder>> contextTypes() {
        return Set.of(ChoiceContext.ReplacementEffectOrder.class);
    }

    /**
     * Combat damage only continues the damage step, which checks state-based actions itself once every event is
     * done; other damage checks them now. Any other event ends as {@link #finishEvent} says once it is complete, or
     * only publishes the state while another effect is still to be ordered.
     */
    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.ReplacementEffectOrder order,
                          ListAnswer answer) {
        if (order.event() instanceof DamageEvent damage) {
            damageSupport.answerReplacementOrder(gameData, order, answer.key());
            return damage.combat() ? Epilogue.MAY_THEN_AUTO_PASS : Epilogue.SBA_MAY_THEN_AUTO_PASS;
        }
        if (order.event() instanceof DrawEvent || order.event() instanceof DrawInstructionEvent) {
            drawService.answerReplacementOrder(gameData, order, answer.key());
            return Epilogue.MAY_THEN_AUTO_PASS;
        }
        if (replacementOrderService.answer(gameData, order, answer.key())
                instanceof ReplacementOrderService.Outcome.Completed<?> completed) {
            return finishEvent(gameData, player, completed.event());
        }
        return Epilogue.PUBLISH_STATE;
    }

    /**
     * Lets an event whose replacement effects were ordered by its player actually happen, and returns how the answer
     * that completed it ends: a land's mana is added (or its colour asked), a life gain, mill or token creation is
     * made and state-based actions are checked.
     */
    public Epilogue finishEvent(GameData gameData, Player player, ReplacementEvent event) {
        return switch (event) {
            case LandManaEvent mana -> manaChoiceSupport.addingManaOfActivation(gameData,
                    () -> finishLandMana(gameData, player, mana));
            case LifeGainEvent gain -> {
                lifeSupport.completeGainLife(gameData, gain);
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS;
            }
            case MillEvent mill -> {
                graveyardService.completeMillAfterReplacementOrder(gameData, mill);
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS;
            }
            case TokenCreationEvent tokens -> {
                StackEntry pendingEntry = gameData.pendingEffectResolutionEntry;
                if (tokens.copyBatch() != null) {
                    tokenCopySupport.createCopiesAfterReplacementOrder(gameData, tokens);
                } else if (pendingEntry != null && gameData.rerunCurrentEffectAfterInteraction) {
                    // The creating effect waits to be resolved again: it creates the ordered tokens itself and goes on
                    // with what it does with them, as it would have had the creation not waited (CR 608.2c).
                    gameData.orderedTokenCreation = tokens;
                } else {
                    List<UUID> createdIds = permanentControlSupport.applyCreateTokenAfterReplacementOrder(gameData, tokens);
                    if (pendingEntry != null) {
                        pendingEntry.getCreatedPermanentIds().addAll(createdIds);
                    }
                }
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS;
            }
            case DamageEvent damage -> throw new IllegalStateException("Damage finishes in DamageSupport");
            case DrawEvent draw -> throw new IllegalStateException("A draw goes on in DrawService");
            case DrawInstructionEvent draws -> throw new IllegalStateException("A draw goes on in DrawService");
            case ZoneMoveEvent move -> throw new IllegalStateException("A zone move is asked about by its outcomes");
        };
    }

    private Epilogue finishLandMana(GameData gameData, Player player, LandManaEvent mana) {
        ManaColor color = landManaReplacementService.finishAfterChoice(gameData, mana);
        if (color == null) {
            return Epilogue.PUBLISH_STATE;
        }
        if (mana.restriction() != null) {
            ManaPool pool = gameData.playerManaPools.get(mana.playerId());
            ManaProvenance provenance = landManaReplacementService.provenanceOf(gameData, mana);
            pool.producing(mana.manaProduction(),
                    () -> mana.restriction().applyTo(pool, color, mana.amount(), provenance));
            return Epilogue.MAY_THEN_AUTO_PASS;
        }
        if (mana.spellOnly()) {
            return chosenManaContinuation.addSpellOnlyMana(gameData, player, color.name(),
                    new ChoiceContext.SpellOnlyManaColorChoice(mana.playerId(),
                            landManaReplacementService.provenanceOf(gameData, mana), mana.amount(),
                            false).withReplacementsApplied().withRiders(mana.riders()));
        }
        ChoiceContext.ManaColorChoice production = mana.production().toBuilder()
                .amount(mana.amount()).replacementsApplied(true).riders(mana.riders()).build();
        manaColorChoiceContinuation.checkChosenColor(gameData, production, color.name());
        return manaColorChoiceContinuation.addChosenMana(gameData, player, production, color.name());
    }
}
