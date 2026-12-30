package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ReduceSpellDamageEffect;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Replacement effects that change how much damage a player is dealt: global multipliers such as
 * Furnace of Rath, the source's, its controller's and the recipient's multipliers (Fiery Emancipation, Gisela,
 * Curse of Bloodletting), the "that much damage plus N" bonuses (Torbran), each one option per effect, Benevolent Unicorn's reduction, and the halving, capping and
 * Ojer Axonil replacements. They only rewrite the amount, so they are pure; when they meet each
 * other or a prevention shield, the order is the affected player's (CR 616.1).
 */
@Component
class PlayerDamageModifiers extends PlayerDamageCandidateSource {

    private static final ReplacementOption.Kind REPLACEMENT = ReplacementOption.Kind.REPLACEMENT;

    private final List<Rule<PlayerDamageContext>> rules;

    PlayerDamageModifiers(GameQueryService gameQueryService, GameLogService gameLogService) {
        super(gameQueryService, gameLogService);
        List<Rule<PlayerDamageContext>> all = new ArrayList<>();
        all.add(globalMultiplierRule(gameQueryService));
        all.add(multiplierRule("SourceMultiplier", this::sourceMultipliers));
        all.add(bonusRule("SourceBonus", ctx -> ctx.combat() ? List.of()
                        : damageModifiers().getDealingSourceDamageBonuses(ctx.gameData(), ctx.entry())));
        all.add(DamageCandidateSource.<PlayerDamageContext>multiplierRule("EnchantedPlayerMultiplier",
                ctx -> damageModifiers().getEnchantedPlayerDamageMultipliers(ctx.gameData(), ctx.playerId())).whole());
        all.add(multiplierRule("RecipientMultiplier", ctx -> damageModifiers().getDamageToRecipientMultipliers(
                ctx.gameData(), ctx.playerId(), ctx.sourceControllerId(), null, ctx.combat())));
        all.add(bonusRule("AdditionalDamageBonus", ctx -> damageModifiers().getAdditionalDamageBonuses(ctx.gameData(),
                damageModifiers().additionalDamageEvent(ctx.entry(), ctx.sourcePermanent(), ctx.source(),
                        ctx.sourceControllerId(), true, ctx.combat(), ctx.playerId(), null))));
        all.add(bonusRule("PerpetualNoncombatBonus", ctx -> ctx.combat() ? List.of()
                : damageModifiers().getPerpetualNoncombatDamageBonuses(ctx.gameData(), ctx.entry())));
        all.add(spellDamageReductionRule());
        all.add(pure("DamageReplacement", REPLACEMENT,
                ctx -> replacedDamage(ctx) != ctx.amount(),
                ctx -> GameText.plain("Change the damage to " + replacedDamage(ctx)),
                ctx -> ctx.event().withAmount(replacedDamage(ctx)),
                PlayerDamageCandidateSource::noLog));
        all.add(pure("OjerAxonil", REPLACEMENT,
                ctx -> ojerDamage(ctx) != ctx.amount(),
                ctx -> GameText.plain("Ojer Axonil: deal " + ojerDamage(ctx) + " damage instead"),
                ctx -> ctx.event().withAmount(ojerDamage(ctx)),
                PlayerDamageCandidateSource::noLog));
        this.rules = List.copyOf(all);
    }

    @Override
    protected List<Rule<PlayerDamageContext>> rules() {
        return rules;
    }

    private DamageModifiers damageModifiers() {
        return gameQueryService.damageModifiers();
    }

    /** The controller's and the source's doublings of the damage, one per effect. */
    private List<DamageModifiers.DamageMultiplier> sourceMultipliers(PlayerDamageContext ctx) {
        return ctx.combat()
                ? damageModifiers().getCombatSourceDamageMultipliers(ctx.gameData(), combatSource(ctx), null,
                        ctx.playerId())
                : damageModifiers().getDealingSourceDamageMultipliers(ctx.gameData(), ctx.entry(), null,
                ctx.playerId());
    }

    /** The creature dealing combat damage, as it last existed on the battlefield. */
    private static Permanent combatSource(PlayerDamageContext ctx) {
        return ctx.sourcePermanent() != null ? ctx.sourcePermanent() : ctx.entry().getSourcePermanentSnapshot();
    }

    /**
     * Benevolent Unicorn: each permanent with {@link ReduceSpellDamageEffect} is its own option, so a
     * multiplier can be applied between two reductions. Only spells dealing damage as themselves are
     * reduced.
     */
    private Rule<PlayerDamageContext> spellDamageReductionRule() {
        return new Rule<PlayerDamageContext>("SpellDamageReduction", REPLACEMENT, true,
                ctx -> damageModifiers().getSpellDamageReduction(ctx.gameData(), ctx.entry()) <= 0 ? List.of()
                        : List.copyOf(spellDamageReductions(ctx.gameData(), gameQueryService).keySet()),
                (ctx, instance) -> spellDamageReductions(ctx.gameData(), gameQueryService).get(instance).label(),
                (ctx, instance) -> ctx.event().withAmount(
                        ctx.amount() - spellDamageReductions(ctx.gameData(), gameQueryService).get(instance).value()),
                (ctx, instance) -> new ApplyResult.Applied<>(ctx.event().withAmount(
                        ctx.amount() - spellDamageReductions(ctx.gameData(), gameQueryService).get(instance).value())));
    }

    private int replacedDamage(PlayerDamageContext ctx) {
        return ctx.combat()
                ? damageModifiers().applyDamageReplacementEffects(ctx.gameData(), ctx.amount())
                : damageModifiers().applyDamageReplacementEffects(ctx.gameData(), ctx.entry(), ctx.playerId(),
                ctx.amount());
    }

    /** Ojer Axonil replaces only noncombat damage. */
    private int ojerDamage(PlayerDamageContext ctx) {
        return ctx.combat() ? ctx.amount() : damageModifiers().applyOjerAxonilDamageReplacement(ctx.gameData(),
                ctx.amount(), ctx.damageSourceColors(), ctx.sourceControllerId(), ctx.playerId());
    }
}
