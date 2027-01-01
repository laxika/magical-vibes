package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastExiledCardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.ResolutionPlayFaces;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.spell.LandPlayService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Casts an exiled card through the shared support during the surrounding effect's resolution. Suspend lets its owner play
 * the card (CR 702.62a), so a suspended card that can be played as a land with one of its faces up, or cast as another
 * face, asks which ({@link ResolutionPlayFaces}), and the play of that face is the next step.
 */
@Component
@RequiredArgsConstructor
public class CastExiledCardWithoutPayingManaCostEffectHandler implements NormalEffectHandlerBean {

    private final ExileFreeCastSupport exileFreeCastSupport;
    private final GameQueryService gameQueryService;
    private final ResolutionPlayFaces resolutionPlayFaces;
    private final CastingPermissionService castingPermissionService;
    private final AdditionalSpellCostService additionalSpellCostService;
    private LandPlayService landPlayService;

    /** Set after construction, as a land play itself needs the effect handlers. */
    @Autowired
    @Lazy
    void setLandPlayService(LandPlayService landPlayService) {
        this.landPlayService = landPlayService;
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CastExiledCardWithoutPayingManaCostEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        CastExiledCardWithoutPayingManaCostEffect castEffect =
                (CastExiledCardWithoutPayingManaCostEffect) effect;
        // A suspend cast is still a cast: an opponent locked to sorcery timing (Teferi, Mage of Zhalfir)
        // can't make it from a resolving trigger outside their own main phase.
        if (castEffect.suspendHaste()
                && gameQueryService.isHeldToSorceryTiming(gameData, entry.getControllerId())) {
            return;
        }
        Player player = new Player(entry.getControllerId(), gameData.playerIdToName.get(entry.getControllerId()));
        ExiledCardEntry exiled = castEffect.suspendHaste() ? gameData.findExiledCard(castEffect.exiledCardId()) : null;
        if (exiled != null) {
            Map<String, SpellFace> faces = resolutionPlayFaces.playableFaces(gameData, player.getId(), exiled.card(),
                    Zone.EXILE, spell -> castingPermissionService.canCastDuringResolution(
                            gameData, player.getId(), spell, Zone.EXILE)
                            && additionalSpellCostService.satisfiableWithoutManaCost(gameData, player.getId(), spell));
            if (faces.size() > 1 && !faces.containsValue(castEffect.face())) {
                resolutionPlayFaces.ask(gameData, player, exiled.card(), faces,
                        new ChoiceContext.SuspendedCardFaceChoice(castEffect, faces));
                return;
            }
            Card face = ResolutionPlayFaces.cardOf(exiled.card(), faces.isEmpty() ? SpellFace.CARD
                    : faces.size() == 1 ? faces.values().iterator().next() : castEffect.face());
            if (face.hasType(CardType.LAND) && landPlayService.playDuringResolution(
                    gameData, player, castEffect.exiledCardId(), face, Zone.EXILE, false)) {
                return;
            }
        }
        exileFreeCastSupport.castFromExileWithoutPaying(
                gameData, player, castEffect.exiledCardId(), castEffect.grantHaste(),
                castEffect.suspendHaste(), false);
    }
}
