package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.effect.SoulEchoUpkeepEffect;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CrumblingSanctuaryDamageReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.NefariousLichDamageReplacementEffect;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.combat.CombatDamageService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * Effects that take over damage to a player wholesale or by a fixed amount: Urza's Armor,
 * all-but-one, Purity, Hostility, Glacial Chasm, Angel of Suffering, Nefarious Lich, Crumbling
 * Sanctuary, Immortal Coil, the opponent-mill replacement, Delaying Shield-style counters, Soul
 * Echo and permanents that take counters for preventing damage to their controller. Effects
 * printed on several permanents offer one option per permanent, so a player with two Delaying
 * Shields chooses which one takes the counters.
 */
@Component
class PlayerDamageFinalReplacements extends PlayerDamageCandidateSource {

    private static final ReplacementOption.Kind PREVENTION = ReplacementOption.Kind.PREVENTION;
    private static final ReplacementOption.Kind REPLACEMENT = ReplacementOption.Kind.REPLACEMENT;

    private final ObjectProvider<DamageSupport> damageSupport;
    private final ObjectProvider<CombatDamageService> combatDamageService;
    private final List<Rule<PlayerDamageContext>> rules;

    PlayerDamageFinalReplacements(GameQueryService gameQueryService, GameLogService gameLogService,
                                  ObjectProvider<DamageSupport> damageSupport,
                                  ObjectProvider<CombatDamageService> combatDamageService) {
        super(gameQueryService, gameLogService);
        this.damageSupport = damageSupport;
        this.combatDamageService = combatDamageService;
        this.rules = List.of(
                effect("CombatDamageMill", REPLACEMENT,
                        ctx -> ctx.combat() && ctx.sourcePermanent() != null
                                && combatDamageService.getObject().hasCombatDamageMillReplacement(
                                ctx.gameData(), ctx.sourcePermanent()),
                        ctx -> named("", ctx.sourceName(), ": mill that many cards instead"),
                        ctx -> {
                            combatDamageService.getObject().replaceCombatDamageWithMill(
                                    ctx.gameData(), ctx.sourcePermanent(), ctx.playerId(), ctx.amount());
                            return prevented(ctx);
                        }),
                wholeEventReplacement("NefariousLich", "Nefarious Lich: exile that many cards from your graveyard instead",
                        ctx -> activeOnBattlefield(ctx, ctx.gameData().playerBattlefields.getOrDefault(ctx.playerId(), List.of()),
                                NefariousLichDamageReplacementEffect.class),
                        ctx -> damageSupport.getObject().applyNefariousLichReplacement(
                                ctx.gameData(), ctx.playerId(), ctx.amount()),
                        " is replaced by Nefarious Lich.").whole(),
                wholeEventReplacement("CrumblingSanctuary", "Crumbling Sanctuary: exile cards from your library instead",
                        ctx -> ctx.gameData().playerBattlefields.values().stream().anyMatch(battlefield ->
                                activeOnBattlefield(ctx, battlefield, CrumblingSanctuaryDamageReplacementEffect.class)),
                        ctx -> damageSupport.getObject().applyCrumblingSanctuaryReplacement(
                                ctx.gameData(), ctx.playerId(), ctx.amount()),
                        " is replaced by Crumbling Sanctuary.").whole(),
                perPermanent("CounterReplacement",
                        ctx -> damageSupport.getObject().damageToControllerCounterReplacementSources(
                                ctx.gameData(), ctx.playerId()),
                        ": put counters on it instead",
                        (ctx, permanent) -> damageSupport.getObject().applyDamageToControllerCounterReplacement(
                                ctx.gameData(), ctx.playerId(), permanent, ctx.amount())).whole(),
                perPermanent("SoulEcho",
                        ctx -> soulEchoes(ctx.gameData(), ctx.playerId()),
                        ": remove echo counters instead",
                        (ctx, permanent) -> damageSupport.getObject().applySoulEchoCounterRemoval(
                                ctx.gameData(), ctx.playerId(), permanent, ctx.amount())).whole(),
                wholeEventReplacement("SoulEchoGone", "Soul Echo: remove echo counters instead",
                        ctx -> ctx.gameData().hasFloatingEffectOnPlayer(ctx.playerId(), SoulEchoUpkeepEffect.class)
                                && soulEchoes(ctx.gameData(), ctx.playerId()).isEmpty(),
                        PlayerDamageContext::amount,
                        " is replaced by a Soul Echo that left the battlefield.").whole());
    }

    /**
     * The Soul Echoes on the battlefield whose "for each 1 damage that would be dealt to you until your next upkeep,
     * you remove an echo counter from this enchantment instead" applies to {@code playerId}, whoever controls them now.
     */
    private List<Permanent> soulEchoes(GameData gameData, UUID playerId) {
        return gameData.floatingEffectsOnPlayer(playerId, SoulEchoUpkeepEffect.class).stream()
                .filter(effect -> playerId.equals(effect.affectedPlayerId()) && effect.sourcePermanentId() != null)
                .map(effect -> gameQueryService.findPermanentById(gameData, effect.sourcePermanentId()))
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
    }

    @Override
    protected List<Rule<PlayerDamageContext>> rules() {
        return rules;
    }

    private Rule<PlayerDamageContext> wholeEventReplacement(String family, String label,
                                       Predicate<PlayerDamageContext> applies,
                                       ToIntFunction<PlayerDamageContext> replace, String logSuffix) {
        return effect(family, REPLACEMENT, applies, ctx -> GameText.plain(label), ctx -> {
            int replaced = replace.applyAsInt(ctx);
            gameLogService.append(ctx.gameData(), GameLog.cardThen(ctx.source(),
                    "'s " + replaced + " damage to " + ctx.playerName() + logSuffix));
            return ctx.event().withAmount(ctx.amount() - replaced);
        });
    }

    /**
     * One option per permanent carrying the effect, labelled "Permanent{@code labelSuffix}"; applying it returns how
     * much damage it took.
     */
    private Rule<PlayerDamageContext> perPermanent(String family, Function<PlayerDamageContext, List<Permanent>> sources,
                              String labelSuffix,
                              BiFunction<PlayerDamageContext, Permanent, Integer> replace) {
        return new Rule<PlayerDamageContext>(family, REPLACEMENT, false,
                ctx -> sources.apply(ctx).stream().map(permanent -> permanent.getId().toString()).toList(),
                (ctx, instance) -> named("", ctx.ref(permanent(ctx, instance)), labelSuffix),
                (ctx, instance) -> ctx.event(),
                (ctx, instance) -> new ApplyResult.Applied<>(ctx.event().withAmount(
                        ctx.amount() - replace.apply(ctx, permanent(ctx, instance)))));
    }

    private Permanent permanent(PlayerDamageContext ctx, String instance) {
        return gameQueryService.findPermanentById(ctx.gameData(), UUID.fromString(instance));
    }

    /** Whether a permanent of {@code battlefield} has {@code effectType} among its active static abilities. */
    private boolean activeOnBattlefield(PlayerDamageContext ctx, List<Permanent> battlefield,
                                        Class<? extends CardEffect> effectType) {
        return battlefield.stream()
                .anyMatch(permanent -> gameQueryService.hasActiveStaticEffect(ctx.gameData(), permanent, effectType));
    }
}
