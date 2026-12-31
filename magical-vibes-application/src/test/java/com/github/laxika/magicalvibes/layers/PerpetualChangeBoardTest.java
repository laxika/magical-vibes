package com.github.laxika.magicalvibes.layers;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardPowerToughnessModifier;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DamageBonusGrant;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GrantedAlternateCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PerpetualChanges;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSpellCastingAbilityToSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The layered board and the bonuses it keeps answer for the perpetual changes the game has now: every kind of change
 * makes the board a new one.
 */
@CardUsed(GrizzlyBears.class)
class PerpetualChangeBoardTest extends BaseCardTest {

    private static final StaticAbility GIVES_ITSELF_A_BOOST =
            StaticAbility.of(new StaticBoostEffect(3, 3, Subjects.source()));

    /** One change of each kind, by the component of {@link PerpetualChanges} that holds it. */
    private static final Map<String, UnaryOperator<PerpetualChanges>> KINDS = Map.ofEntries(
            Map.entry("intensity", changes -> changes.withIntensity(2)),
            Map.entry("powerToughnessModifier",
                    changes -> changes.withPowerToughnessModifier(new CardPowerToughnessModifier(1, 1))),
            Map.entry("basePowerToughness",
                    changes -> changes.withBasePowerToughness(new PerpetualChanges.BasePowerToughness(5, 5, 1))),
            Map.entry("battlefieldEffects", changes -> changes.gainBattlefieldEffects(List.of(new DrawCardEffect(1)))),
            Map.entry("spellCastingAbilities", changes -> changes.gainSpellCastingAbility(
                    new GrantSpellCastingAbilityToSpellsEffect(Keyword.CONVOKE, null))),
            Map.entry("toxicValue", changes -> changes.withToxicValue(1)),
            Map.entry("genericCostIncrease", changes -> changes.withGenericCostIncrease(-1)),
            Map.entry("manaCostIncrease", changes -> changes.incorporate(new ManaCost("{R}"))),
            Map.entry("noncombatDamageBonuses",
                    changes -> changes.gainNoncombatDamageBonus(new DamageBonusGrant(null, null, 1))),
            Map.entry("castWithManaOfAnyColor", changes -> changes.withCastWithManaOfAnyColor(true)),
            Map.entry("exiledInsteadOfDying", changes -> changes.withExiledInsteadOfDying(true)),
            Map.entry("lostTriggeredEffects", changes -> changes.loseTriggeredEffects(Set.of(new DrawCardEffect(1)))),
            Map.entry("abilities", changes -> changes.gainAbility(GIVES_ITSELF_A_BOOST)),
            Map.entry("cardTypes", changes -> changes.gainCardTypes(Set.of(CardType.ARTIFACT))),
            Map.entry("subtypes", changes -> changes.gainSubtypes(Set.of(CardSubtype.GOBLIN))),
            Map.entry("supertypes", changes -> changes.gainSupertypes(Set.of(CardSupertype.LEGENDARY))),
            Map.entry("colors", changes -> changes.withColors(Set.of(CardColor.BLUE))),
            Map.entry("manaCost",
                    changes -> changes.withManaCost(new PerpetualChanges.ReplacedManaCost("{1}{G}", "{5}"))),
            Map.entry("creatureTypesReplaced", changes -> changes.withCreatureTypesReplaced(true)),
            Map.entry("alternateCasts", changes -> changes.gainAlternateCast(
                    new GrantedAlternateCast(AlternateHandCast.blitz("{R}"), false))),
            Map.entry("keywords", changes -> changes.gainKeywords(Set.of(Keyword.FLYING))),
            Map.entry("lostKeywords", changes -> changes.withLostKeywords(Set.of(Keyword.FLYING))),
            Map.entry("extraKeywordInstances",
                    changes -> changes.withExtraKeywordInstances(Map.of(Keyword.EXALTED, 1))),
            Map.entry("unearth", changes -> changes.withUnearth(true)));

    static Stream<String> kinds() {
        return Arrays.stream(PerpetualChanges.class.getRecordComponents()).map(RecordComponent::getName);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("kinds")
    @DisplayName("Every kind of perpetual change makes the kept board a new one, and undoing it another one")
    void everyKindChangesTheBoard(String kind) {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        gqs.getEffectivePower(gd, bears);
        Object before = gd.layeredBoardCache;
        gqs.getEffectivePower(gd, bears);
        assertThat(gd.layeredBoardCache).as("a query that changes nothing keeps the board").isSameAs(before);

        gd.changePerpetually(bears.getOriginalCard().getId(), KINDS.get(kind));
        gqs.getEffectivePower(gd, bears);
        Object changed = gd.layeredBoardCache;
        assertThat(changed).isNotSameAs(before);

        gd.changePerpetually(bears.getOriginalCard().getId(), changes -> PerpetualChanges.NONE);
        gqs.getEffectivePower(gd, bears);
        assertThat(gd.layeredBoardCache).isNotSameAs(changed);
    }

    @Test
    @DisplayName("A kept bonus follows a perpetual boost, base power, granted static ability and keyword at once")
    void keptBonusFollows() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);

        change(gd, bears, KINDS.get("powerToughnessModifier"));
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        change(gd, bears, KINDS.get("basePowerToughness"));
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(6);
        change(gd, bears, KINDS.get("abilities"));
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(9);

        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();
        change(gd, bears, KINDS.get("keywords"));
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();
        change(gd, bears, KINDS.get("lostKeywords"));
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("The board follows perpetual types, subtypes, supertypes and colors at once")
    void characteristicsFollow() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        assertThat(gqs.isArtifact(gd, bears)).isFalse();
        assertThat(gqs.getEffectiveColors(gd, bears)).containsExactly(CardColor.GREEN);
        assertThat(gqs.hasEffectiveSupertype(gd, bears, CardSupertype.LEGENDARY)).isFalse();

        change(gd, bears, KINDS.get("cardTypes"));
        change(gd, bears, KINDS.get("supertypes"));
        change(gd, bears, KINDS.get("manaCostIncrease"));

        assertThat(gqs.isArtifact(gd, bears)).isTrue();
        assertThat(gqs.hasEffectiveSupertype(gd, bears, CardSupertype.LEGENDARY)).isTrue();
        assertThat(gqs.getEffectiveColors(gd, bears)).containsExactlyInAnyOrder(CardColor.GREEN, CardColor.RED);

        change(gd, bears, KINDS.get("colors"));
        assertThat(gqs.getEffectiveColors(gd, bears)).containsExactlyInAnyOrder(CardColor.BLUE, CardColor.RED);
    }

    @Test
    @DisplayName("A perpetual change in a simulated game or in the game it was copied from stays out of the other")
    void copiesChangeApart() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        change(gd, bears, KINDS.get("powerToughnessModifier"));
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);

        GameData copy = gd.simulationCopy();
        Permanent copied = copy.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getId().equals(bears.getId())).findFirst().orElseThrow();
        assertThat(copy.perpetual(bears.getOriginalCard().getId()))
                .isSameAs(gd.perpetual(bears.getOriginalCard().getId()));

        change(copy, copied, changes -> changes.boosted(1, 1));
        assertThat(gqs.getEffectivePower(copy, copied)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);

        change(gd, bears, changes -> changes.boosted(4, 4));
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(7);
        assertThat(gqs.getEffectivePower(copy, copied)).isEqualTo(4);
    }

    private static void change(GameData game, Permanent permanent, UnaryOperator<PerpetualChanges> change) {
        game.changePerpetually(permanent.getOriginalCard().getId(), change);
    }
}
