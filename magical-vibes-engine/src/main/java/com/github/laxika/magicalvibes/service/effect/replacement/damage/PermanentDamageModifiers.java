package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Replacement effects that change how much damage a permanent is dealt: Benevolent Unicorn's
 * reduction, the "that much damage plus N" bonuses, the source's, its controller's and the recipient's
 * multipliers (Gisela's doubling for an opponent's permanent), each one option per effect, and the halving
 * and capping replacements. They only rewrite the amount, so they are pure.
 */
@Component
class PermanentDamageModifiers extends PermanentDamageCandidateSource {

    private static final ReplacementOption.Kind REPLACEMENT = ReplacementOption.Kind.REPLACEMENT;

    private final List<Rule<PermanentDamageContext>> rules;

    PermanentDamageModifiers(GameQueryService gameQueryService, GameLogService gameLogService) {
        super(gameQueryService, gameLogService);
        this.rules = List.of(
                globalMultiplierRule(gameQueryService),
                multiplierRule("SourceMultiplier", this::sourceMultipliers),
                bonusRule("SourceBonus", ctx -> ctx.combat() ? List.of()
                        : damageModifiers().getDealingSourceDamageBonuses(ctx.gameData(), ctx.entry(),
                                ctx.damageSource())),
                spellDamageReductionRule(),
                bonusRule("AdditionalDamageBonus", ctx -> damageModifiers().getAdditionalDamageBonuses(ctx.gameData(),
                        damageModifiers().additionalDamageEvent(ctx.entry(), ctx.damageSource(), ctx.sourceCard(),
                                ctx.sourceControllerId(), ctx.dealtByStackEntry(), ctx.combat(),
                                ctx.targetControllerId(), ctx.target()))),
                bonusRule("PerpetualNoncombatBonus", ctx -> ctx.combat() ? List.of()
                        : damageModifiers().getPerpetualNoncombatDamageBonuses(ctx.gameData(), ctx.entry())),
                multiplierRule("RecipientMultiplier", this::recipientMultipliers),
                pure("DamageReplacement", REPLACEMENT,
                        ctx -> replacedDamage(ctx) != ctx.amount(),
                        ctx -> GameText.plain("Change the damage to " + replacedDamage(ctx)),
                        ctx -> ctx.event().withAmount(replacedDamage(ctx)),
                        PermanentDamageCandidateSource::noLog));
    }

    @Override
    protected List<Rule<PermanentDamageContext>> rules() {
        return rules;
    }

    private DamageModifiers damageModifiers() {
        return gameQueryService.damageModifiers();
    }

    /** Gisela: doubling keyed on who controls the damage source, as the spell or the fighting permanent. */
    private List<DamageModifiers.DamageMultiplier> recipientMultipliers(PermanentDamageContext ctx) {
        if (ctx.combat()) {
            return damageModifiers().getDamageToRecipientMultipliers(ctx.gameData(), ctx.targetControllerId(),
                    ctx.sourceControllerId(), ctx.target().getId(), true);
        }
        UUID sourceControllerId = ctx.dealtByStackEntry() ? ctx.entry().getControllerId()
                : gameQueryService.findPermanentController(ctx.gameData(), ctx.event().explicitSource().getId());
        if (sourceControllerId == null) {
            sourceControllerId = ctx.entry().getControllerId();
        }
        return damageModifiers().getDamageToRecipientMultipliers(ctx.gameData(), ctx.targetControllerId(),
                sourceControllerId, ctx.target().getId(), false);
    }

    /**
     * The controller's and the source's doublings of the damage; a fighting or biting permanent's
     * own doublings count too when it isn't the stack entry's source. Combat damage to a creature
     * also gets that creature's own doublings.
     */
    private List<DamageModifiers.DamageMultiplier> sourceMultipliers(PermanentDamageContext ctx) {
        if (ctx.combat()) {
            List<DamageModifiers.DamageMultiplier> multipliers = new ArrayList<>(
                    damageModifiers().getCombatSourceDamageMultipliers(ctx.gameData(), ctx.damageSource(),
                            ctx.target(), null));
            if (gameQueryService.isCreature(ctx.gameData(), ctx.target())) {
                multipliers.addAll(damageModifiers().getCombatDamageToCreatureMultipliers(ctx.gameData(),
                        ctx.target()));
            }
            return multipliers;
        }
        Permanent explicitSource = ctx.event().explicitSource();
        if (explicitSource != null && !explicitSource.getId().equals(ctx.entry().getSourcePermanentId())) {
            return damageModifiers().getExplicitSourceDamageMultipliers(ctx.gameData(), ctx.entry(), explicitSource,
                    ctx.target(), ctx.targetControllerId());
        }
        return damageModifiers().getDealingSourceDamageMultipliers(ctx.gameData(), ctx.entry(), ctx.target(),
                ctx.targetControllerId());
    }

    private int replacedDamage(PermanentDamageContext ctx) {
        return damageModifiers().applyDamageReplacementEffects(ctx.gameData(), ctx.amount());
    }

    /** Benevolent Unicorn, one option each; only spells dealing damage as themselves are reduced. */
    private Rule<PermanentDamageContext> spellDamageReductionRule() {
        return new Rule<>("SpellDamageReduction", REPLACEMENT, true,
                ctx -> !ctx.dealtByStackEntry()
                        || damageModifiers().getSpellDamageReduction(ctx.gameData(), ctx.entry()) <= 0 ? List.of()
                        : List.copyOf(spellDamageReductions(ctx.gameData(), gameQueryService).keySet()),
                (ctx, instance) -> spellDamageReductions(ctx.gameData(), gameQueryService).get(instance).label(),
                (ctx, instance) -> ctx.event().withAmount(
                        ctx.amount() - spellDamageReductions(ctx.gameData(), gameQueryService).get(instance).value()),
                (ctx, instance) -> new ApplyResult.Applied<>(ctx.event().withAmount(
                        ctx.amount() - spellDamageReductions(ctx.gameData(), gameQueryService).get(instance).value())));
    }
}
