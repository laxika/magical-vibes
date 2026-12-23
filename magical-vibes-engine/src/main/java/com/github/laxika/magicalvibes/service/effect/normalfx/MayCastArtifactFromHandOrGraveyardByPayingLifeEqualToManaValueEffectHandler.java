package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastArtifactFromHandOrGraveyardByPayingLifeEqualToManaValueEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class MayCastArtifactFromHandOrGraveyardByPayingLifeEqualToManaValueEffectHandler
        implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MayCastArtifactFromHandOrGraveyardByPayingLifeEqualToManaValueEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        List<Card> eligible = new ArrayList<>();

        gameData.playerHands.getOrDefault(controllerId, List.of()).stream()
                .filter(card -> !artifactFaces(gameData, gameQueryService, controllerId, card, Zone.HAND).isEmpty())
                .forEach(eligible::add);
        gameData.playerGraveyards.getOrDefault(controllerId, List.of()).stream()
                .filter(card -> !artifactFaces(gameData, gameQueryService, controllerId, card, Zone.GRAVEYARD).isEmpty())
                .forEach(eligible::add);

        for (int i = eligible.size() - 1; i >= 0; i--) {
            Card card = eligible.get(i);
            gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                    card,
                    controllerId,
                    List.of(effect),
                    GameText.builder()
                            .ref(FaceDownVisibility.ref(gameData, entry))
                            .text(" — Cast ")
                            .ref(FaceDownVisibility.ref(gameData, card))
                            .text(" by paying life equal to its mana value?")
                            .build()
            ));
        }
    }

    /**
     * The faces of {@code card} that {@code playerId} may cast from {@code zone} as an artifact spell by paying life
     * equal to that face's mana value, each judged by its own characteristics alone (CR 712.8c, 719.3a).
     */
    public static Set<SpellFace> artifactFaces(GameData gameData, GameQueryService gameQueryService, UUID playerId,
                                               Card card, Zone zone) {
        Set<SpellFace> faces = EnumSet.of(SpellFace.CARD, SpellFace.BACK_FACE, SpellFace.PROTOTYPED);
        faces.removeIf(face -> {
            Card characteristics = CastAnnouncer.characteristics(card, face);
            return characteristics == null
                    || !gameQueryService.cardHasType(characteristics, CardType.ARTIFACT, gameData, playerId)
                    || gameQueryService.cardHasType(characteristics, CardType.LAND, gameData, playerId)
                    || !canPayLife(gameData, gameQueryService, playerId, characteristics)
                    || (zone == Zone.GRAVEYARD
                    ? !gameQueryService.canCastSpellFromZone(gameData, characteristics, zone, playerId)
                    : characteristics.isCastOnlyFromGraveyard());
        });
        return faces;
    }

    private static boolean canPayLife(GameData gameData, GameQueryService gameQueryService, UUID playerId, Card card) {
        return gameQueryService.canPayLifeForCosts(gameData, playerId, gameData.manaValueOf(card));
    }
}
