package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.LosesStaticAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.DamageToThisCantBePreventedOrRedirectedEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeRegeneratedEffect;
import com.github.laxika.magicalvibes.model.effect.CanBlockAnyNumberOfCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.GrantAdditionalBlockEffect;
import com.github.laxika.magicalvibes.model.effect.AllowTargetCreatureToAdaptEffect;
import com.github.laxika.magicalvibes.model.effect.AllowTargetPlayerToTargetSourceIgnoringShroudEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockSourceEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DampingEngineEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.IgnoreSourceAuraEffectsUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockSourceEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class GameDataPermanentEffectTest {

    private GameData gd;
    private final UUID creatureId = UUID.randomUUID();
    private final UUID otherCreatureId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        gd = new GameData(UUID.randomUUID(), "test", UUID.randomUUID(), "Player1");
    }

    private FloatingContinuousEffect on(UUID permanentId, CardEffect effect, Duration duration) {
        return gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Test", null, UUID.randomUUID(), effect,
                permanentId, duration));
    }

    @Test
    @DisplayName("An effect a resolution makes on a permanent is found on that permanent only")
    void effectOnPermanentAppliesToThatPermanent() {
        StackEntry entry = new StackEntry(new Card(), UUID.randomUUID());

        gd.addEffectOnPermanent(entry, new CantBlockEffect(), creatureId, Duration.UNTIL_END_OF_TURN);

        assertThat(gd.hasFloatingEffectOnPermanent(creatureId, CantBlockEffect.class)).isTrue();
        assertThat(gd.hasFloatingEffectOnPermanent(otherCreatureId, CantBlockEffect.class)).isFalse();
        assertThat(gd.floatingEffectsOnPermanent(creatureId, CantBlockEffect.class).getFirst().controllerId())
                .isEqualTo(entry.getControllerId());
    }

    @Test
    @DisplayName("The newest requirement that names a player is the one the creature must attack")
    void newestNamedDefenderWins() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        assertThat(FloatingCombatRules.mustAttackDefender(gd, creatureId)).isNull();
        on(creatureId, MustAttackEffect.target(first), Duration.UNTIL_END_OF_TURN);
        on(creatureId, MustAttackEffect.target(second), Duration.UNTIL_END_OF_TURN);
        on(creatureId, new MustAttackEffect(), Duration.UNTIL_END_OF_TURN);

        assertThat(FloatingCombatRules.mustAttackDefender(gd, creatureId)).isEqualTo(second);
    }

    @Test
    @DisplayName("Additional blocks add up, and \"any number\" overrides the count")
    void additionalBlocksAddUp() {
        on(creatureId, new GrantAdditionalBlockEffect(1), Duration.UNTIL_END_OF_TURN);
        on(creatureId, new GrantAdditionalBlockEffect(2), Duration.UNTIL_END_OF_TURN);
        assertThat(gd.additionalBlocksThisTurn(creatureId)).isEqualTo(3);

        on(creatureId, new CanBlockAnyNumberOfCreaturesEffect(), Duration.UNTIL_END_OF_TURN);
        assertThat(gd.additionalBlocksThisTurn(creatureId)).isEqualTo(Integer.MAX_VALUE);
        assertThat(gd.additionalBlocksThisTurn(otherCreatureId)).isZero();
    }

    @Test
    @DisplayName("Resolved rules against regenerating, preventing and an ability apply to their own permanent only")
    void rulesApplyToTheirOwnPermanent() {
        on(creatureId, new CantBeRegeneratedEffect(), Duration.UNTIL_END_OF_TURN);
        on(creatureId, new DamageToThisCantBePreventedOrRedirectedEffect(), Duration.UNTIL_END_OF_TURN);
        on(creatureId, new LosesStaticAbilitiesEffect(PreventDamageEffect.class), Duration.UNTIL_END_OF_TURN);

        assertThat(gd.cantBeRegenerated(creatureId)).isTrue();
        assertThat(gd.damageCantBePreventedOrRedirected(creatureId)).isTrue();
        assertThat(gd.removesOwnStaticAbility(creatureId, PreventDamageEffect.class)).isTrue();
        assertThat(gd.cantBeRegenerated(otherCreatureId)).isFalse();
        assertThat(gd.damageCantBePreventedOrRedirected(otherCreatureId)).isFalse();
        assertThat(gd.removesOwnStaticAbility(otherCreatureId, PreventDamageEffect.class)).isFalse();
    }

    @Test
    @DisplayName("Turn-long and combat-long block requirements both name the attackers to block")
    void requiredBlockSourcesCoverBothDurations() {
        UUID turnAttacker = UUID.randomUUID();
        UUID combatAttacker = UUID.randomUUID();
        on(creatureId, new MustBlockSourceEffect(turnAttacker), Duration.UNTIL_END_OF_TURN);
        FloatingContinuousEffect combatLong = on(creatureId, new MustBlockSourceEffect(combatAttacker, null, true),
                Duration.UNTIL_END_OF_COMBAT);

        assertThat(gd.requiredBlockSourceIds(creatureId)).containsExactly(turnAttacker, combatAttacker);

        gd.endFloatingEffect(combatLong);
        assertThat(gd.requiredBlockSourceIds(creatureId)).containsExactly(turnAttacker);

        on(creatureId, new MustBlockSourceEffect(turnAttacker), Duration.UNTIL_END_OF_TURN);
        assertThat(gd.requiredBlockSourceCounts(creatureId)).containsExactly(java.util.Map.entry(turnAttacker, 2));
    }

    @Test
    @DisplayName("The attackers a creature can't block are those its effects name")
    void cantBlockSourcesAreNamed() {
        UUID attacker = UUID.randomUUID();
        on(creatureId, new CantBlockSourceEffect(attacker), Duration.UNTIL_END_OF_TURN);

        assertThat(gd.cantBlockSourceIds(creatureId)).containsExactly(attacker);
        assertThat(gd.cantBlockSourceIds(otherCreatureId)).isEmpty();
    }

    @Test
    @DisplayName("Only the player who paid ignores the permanent's effect")
    void onlyThePayingPlayerIgnoresTheEffect() {
        UUID payer = UUID.randomUUID();
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Test", null, payer,
                new IgnoreSourceAuraEffectsUntilEndOfTurnEffect(), creatureId, Duration.UNTIL_END_OF_TURN));

        assertThat(gd.ignoresEffectOf(creatureId, IgnoreSourceAuraEffectsUntilEndOfTurnEffect.class, payer)).isTrue();
        assertThat(gd.ignoresEffectOf(creatureId, IgnoreSourceAuraEffectsUntilEndOfTurnEffect.class,
                UUID.randomUUID())).isFalse();
        assertThat(gd.ignoresEffectOf(creatureId, DampingEngineEffect.class, payer))
                .isFalse();
    }

    @Test
    @DisplayName("Only the named player may target the permanent as though it didn't have shroud")
    void shroudIsIgnoredOnlyForTheNamedPlayer() {
        UUID named = UUID.randomUUID();
        on(creatureId, new AllowTargetPlayerToTargetSourceIgnoringShroudEffect(named), Duration.UNTIL_END_OF_TURN);

        assertThat(gd.mayTargetIgnoringShroud(creatureId, named)).isTrue();
        assertThat(gd.mayTargetIgnoringShroud(creatureId, UUID.randomUUID())).isFalse();
        assertThat(gd.mayTargetIgnoringShroud(otherCreatureId, named)).isFalse();
    }

    @Test
    @DisplayName("Each Adapt override is used up once")
    void adaptOverrideIsUsedUp() {
        on(creatureId, new AllowTargetCreatureToAdaptEffect(), Duration.UNTIL_END_OF_TURN);

        assertThat(gd.useAdaptOverride(creatureId)).isTrue();
        assertThat(gd.useAdaptOverride(creatureId)).isFalse();
    }

    @Test
    @DisplayName("Each regeneration shield is its own effect on the permanent, used up one at a time")
    void regenerationShieldsAreUsedOneAtATime() {
        WaitingEffects.addRegenerationShields(gd, creatureId, 2);

        assertThat(gd.regenerationShieldCount(creatureId)).isEqualTo(2);
        assertThat(gd.useOldestEffectOnPermanent(creatureId, RegenerationShield.class)).isTrue();
        assertThat(gd.regenerationShieldCount(creatureId)).isEqualTo(1);
        assertThat(gd.regenerationShieldCount(otherCreatureId)).isZero();
        assertThat(gd.useOldestEffectOnPermanent(otherCreatureId, RegenerationShield.class)).isFalse();
    }
}
