package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AddRestrictedManaWhenLandTappedForManaEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Resolves Snowfall's "its controller may add an additional {U} … {U}{U} instead … spend this mana only …" from the
 * stack entry of the triggered mana ability (CR 605.4a): the land's controller is asked whether to add the restricted
 * mana, the snow amount when the land, as it is or as it last existed, is snow. The ability resolves at once, so its
 * question is asked at once, ahead of any prompt already open (a cost payment the land was tapped for, another mana
 * ability's question), which waits until it is answered. The answer is applied by
 * {@code AddRestrictedManaWhenLandTappedForManaMayHandler}, from the question's choosing player and its event value
 * (the amount).
 */
@Component
@RequiredArgsConstructor
public class AddRestrictedManaWhenLandTappedForManaEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AddRestrictedManaWhenLandTappedForManaEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var mana = (AddRestrictedManaWhenLandTappedForManaEffect) effect;
        Permanent tappedLand = TappedLandManaSupport.tappedLand(gameData, gameQueryService, entry);
        UUID recipientId = TappedLandManaSupport.tappedPermanentController(gameData, gameQueryService, entry);
        if (tappedLand == null || recipientId == null || gameData.playerManaPools.get(recipientId) == null) {
            return;
        }
        boolean snow = gameQueryService.hasEffectiveSupertype(gameData, tappedLand, CardSupertype.SNOW);
        int amount = snow ? mana.snowAmount() : mana.amount();
        if (amount <= 0) {
            return;
        }
        GameText description = GameText.builder()
                .ref(FaceDownVisibility.ref(gameData, entry))
                .text(" — add " + manaSymbols(mana, amount) + " (" + mana.restriction().description() + ")?")
                .build();
        PendingMayAbility question = new PendingMayAbility(entry.getCard(), entry.getControllerId(),
                List.of(mana), description, null, null, entry.getSourcePermanentId(), 0, 0, null, null,
                recipientId, null, null, amount);
        gameData.pendingMayAbilities.addFirst(question);
        interactionHandlerRegistry.beginAhead(gameData,
                new PendingInteraction.MayAbilityChoice(recipientId, description, null));
    }

    private static String manaSymbols(AddRestrictedManaWhenLandTappedForManaEffect mana, int amount) {
        return ("{" + mana.color().getCode() + "}").repeat(amount);
    }
}
