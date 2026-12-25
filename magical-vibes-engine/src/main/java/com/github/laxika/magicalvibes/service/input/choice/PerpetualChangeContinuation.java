package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.DamageBonusGrant;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GrantedAlternateCast;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.PerpetualCardChange;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SpellCastingAbilityGrantingEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseCardFromHandToPerpetuallyGrantStaticEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.PerpetualCardPowerToughnessSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/** A card chosen in hand changes perpetually. */
@Component
@RequiredArgsConstructor
public class PerpetualChangeContinuation implements CardChoiceContinuation<CardChoiceContext.ChangePerpetually> {

    private final ChooseCardFromHandToPerpetuallyGrantStaticEffectHandler grantStaticEffectHandler;
    private final GameLogService gameLogService;

    @Override
    public Set<Class<? extends CardChoiceContext.ChangePerpetually>> contextTypes() {
        return Set.of(CardChoiceContext.ChangePerpetually.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext.ChangePerpetually context,
                          List<Card> chosen) {
        if (!chosen.isEmpty()) {
            chosen.forEach(card -> context.changes().forEach(change -> change(gameData, player, card, change)));
        } else if (gameData.pendingEffectResolutionEntry != null) {
            grantStaticEffectHandler.resolveFallback(
                    gameData, gameData.pendingEffectResolutionEntry, context.ifDeclined());
        }
        return Epilogue.FINISH;
    }

    private void change(GameData gameData, Player player, Card card, PerpetualCardChange change) {
        switch (change) {
            case PerpetualCardChange.Boost boost -> PerpetualCardPowerToughnessSupport.remember(
                    gameData, card, boost.power(), boost.toughness());
            case PerpetualCardChange.GainKeywords gained ->
                    gameData.grantPerpetualKeywords(card.getId(), gained.keywords());
            case PerpetualCardChange.GainAbility gained ->
                    gameData.grantPerpetualAbility(card.getId(), gained.ability());
            case PerpetualCardChange.GainStaticEffect gained ->
                    gainStaticEffect(gameData, player, card, gained.staticEffect());
            case PerpetualCardChange.GainSpellCastingAbility gained ->
                    gainSpellCastingAbility(gameData, card, gained.grant());
            case PerpetualCardChange.GainBlitz ignored -> gainBlitz(gameData, card);
            case PerpetualCardChange.IncreaseNoncombatDamage increase -> GameData.addDamageBonusGrant(
                    gameData.perpetualNoncombatDamageBonuses, card.getId(),
                    new DamageBonusGrant(null, null, increase.amount()));
            case PerpetualCardChange.IncorporateManaCost incorporated -> gameData.perpetualManaCostIncreases.merge(
                    card.getId(), new ManaCost(incorporated.manaCost()), ManaCost::increasedBy);
        }
    }

    private void gainStaticEffect(GameData gameData, Player player, Card card, CardEffect staticEffect) {
        Card changed = card.createRuntimeCopy();
        changed.addStaticEffect(staticEffect);
        changed.freeze();
        gameData.playerHands.get(player.getId())
                .replaceAll(inHand -> inHand.getId().equals(card.getId()) ? changed : inHand);
        // A change to a card chosen in a hand names no card: a hand is a hidden zone (CR 400.2).
        gameLogService.append(gameData, GameLog.text("A card in " + player.getUsername()
                + "'s hand perpetually gains its additional enters-with-shield ability."));
    }

    private static void gainSpellCastingAbility(GameData gameData, Card card,
                                                SpellCastingAbilityGrantingEffect grant) {
        gameData.perpetualCardSpellCastingAbilityGrants.compute(card.getId(), (ignored, existing) -> {
            List<SpellCastingAbilityGrantingEffect> grants =
                    existing == null ? new ArrayList<>() : new ArrayList<>(existing);
            if (!grants.contains(grant)) {
                grants.add(grant);
            }
            return Collections.synchronizedList(grants);
        });
    }

    private static void gainBlitz(GameData gameData, Card card) {
        String blitzCost = gameData.baseManaCostOf(card);
        if (blitzCost != null
                && card.getCastingOption(AlternateHandCast.class).filter(AlternateHandCast::blitz).isEmpty()) {
            // Haste, the dies-draw ability and the end-step sacrifice come from the blitz cost having been paid as the
            // permanent enters (CR 702.152a), not from abilities of the card.
            gameData.grantPerpetualAlternateCast(card.getId(),
                    new GrantedAlternateCast(AlternateHandCast.blitz(blitzCost), false));
        }
    }
}
