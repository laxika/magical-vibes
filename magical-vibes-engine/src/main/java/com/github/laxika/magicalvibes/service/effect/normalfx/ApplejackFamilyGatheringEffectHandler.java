package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.TokenProfile;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ApplejackFamilyGatheringEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Resolves Applejack's choice of an owned outside-the-game toy. */
@Component
public class ApplejackFamilyGatheringEffectHandler implements NormalEffectHandlerBean {

    private final InteractionHandlerRegistry interactionHandlerRegistry;

    public ApplejackFamilyGatheringEffectHandler(InteractionHandlerRegistry interactionHandlerRegistry) {
        this.interactionHandlerRegistry = interactionHandlerRegistry;
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ApplejackFamilyGatheringEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        List<Card> toys = gameData.playerSideboards.getOrDefault(controllerId, List.of()).stream()
                .filter(card -> card.getSubtypes().contains(CardSubtype.TOY)).toList();
        if (!toys.isEmpty()) {
            interactionHandlerRegistry.begin(gameData,
                    PendingInteraction.CardPick.one(controllerId, toys,
                            GameText.plain("Choose a toy."), new CardChoiceContext.MakeTokenOfOutsideGameToy()));
        }
    }

    /** Adds the chosen toy's token and Family Gathering follow-up effects to the parked entry. */
    public void completeChoice(GameData gameData, Card toy) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        if (entry == null) {
            throw new IllegalStateException("No pending Applejack effect resolution");
        }

        boolean wings = hasWings(toy);
        boolean horn = hasHorn(toy);
        List<CardEffect> followUps = new ArrayList<>();
        followUps.add(toyToken(toy, wings));
        if (horn) {
            followUps.add(new ScryEffect(2));
        } else if (!wings) {
            followUps.add(CreateTokenEffect.ofFoodToken(1));
        }
        entry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, followUps);
    }

    private static CreateTokenEffect toyToken(Card toy, boolean wings) {
        List<CardColor> colors = toy.getColors() == null ? List.of() : toy.getColors();
        List<CardSubtype> subtypes = toy.getSubtypes() == null ? List.of() : toy.getSubtypes();
        CreateTokenEffect token = CreateTokenEffect.of(TokenProfile.of(CardType.CREATURE, toy.getName(), new Fixed(2),
                new Fixed(2), colors, subtypes));
        return wings ? token.withKeywords(Keyword.FLYING) : token;
    }

    private static boolean hasWings(Card card) {
        return card.getSubtypes() != null && card.getSubtypes().contains(CardSubtype.PEGASUS)
                || card.getKeywords() != null && card.getKeywords().contains(Keyword.FLYING);
    }

    private static boolean hasHorn(Card card) {
        return card.getSubtypes() != null && card.getSubtypes().contains(CardSubtype.UNICORN);
    }
}
