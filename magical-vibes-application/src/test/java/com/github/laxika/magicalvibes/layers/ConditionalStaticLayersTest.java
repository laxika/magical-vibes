package com.github.laxika.magicalvibes.layers;

import com.github.laxika.magicalvibes.cards.a.ApostleOfInvasion;
import com.github.laxika.magicalvibes.cards.b.BadMoon;
import com.github.laxika.magicalvibes.cards.b.BaneslayerAspirant;
import com.github.laxika.magicalvibes.cards.c.Chillerpillar;
import com.github.laxika.magicalvibes.cards.c.CloisterGargoyle;
import com.github.laxika.magicalvibes.cards.d.DragonsRageChanneler;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GoblinGloryChaser;
import com.github.laxika.magicalvibes.cards.g.GodheadOfAwe;
import com.github.laxika.magicalvibes.cards.g.GravitationalShift;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HellkiteHatchling;
import com.github.laxika.magicalvibes.cards.i.Incite;
import com.github.laxika.magicalvibes.cards.l.Levitation;
import com.github.laxika.magicalvibes.cards.l.LivingConundrum;
import com.github.laxika.magicalvibes.cards.o.OriKeeperOfSongs;
import com.github.laxika.magicalvibes.cards.p.PalladiaMorsTheRuiner;
import com.github.laxika.magicalvibes.cards.s.SkymarcherAspirant;
import com.github.laxika.magicalvibes.cards.s.StudentOfWarfare;
import com.github.laxika.magicalvibes.cards.s.SwiftwingAssailant;
import com.github.laxika.magicalvibes.cards.t.TheTarrasque;
import com.github.laxika.magicalvibes.cards.w.WaywardAngel;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

/**
 * "As long as" abilities apply in the layers with every other continuous effect: in timestamp order, seen by the effects
 * of later layers, and with an answer that follows what their condition reads.
 */
@CardUsed({ApostleOfInvasion.class, BadMoon.class, BaneslayerAspirant.class, Chillerpillar.class, CloisterGargoyle.class,
        DragonsRageChanneler.class, Forest.class, GiantGrowth.class, GoblinGloryChaser.class, GodheadOfAwe.class,
        GravitationalShift.class, GrizzlyBears.class, HellkiteHatchling.class, Incite.class, Levitation.class,
        LivingConundrum.class, OriKeeperOfSongs.class, PalladiaMorsTheRuiner.class, SkymarcherAspirant.class,
        StudentOfWarfare.class, SwiftwingAssailant.class, TheTarrasque.class, WaywardAngel.class})
class ConditionalStaticLayersTest extends BaseCardTest {

    /** What a test changes, directly and past every engine method that might drop a cached board. */
    private interface Change {
        void make(GameData gameData, Permanent source, UUID controllerId, UUID opponentId);
    }

    private Permanent add(Card card) {
        card.setOwnerId(player1.getId());
        Permanent permanent = new Permanent(card);
        gd.playerBattlefields.get(player1.getId()).add(permanent);
        return permanent;
    }

    private String powerToughness(Permanent permanent) {
        return gqs.getEffectivePower(gd, permanent) + "/" + gqs.getEffectiveToughness(gd, permanent);
    }

    private void fillGraveyardForThreshold() {
        harness.setGraveyard(player1, Stream.<Card>generate(GrizzlyBears::new).limit(7).toList());
    }

    private void fillGraveyardForDelirium() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new Forest(), new GiantGrowth(), new Levitation()));
    }

    @Test
    @DisplayName("A level's base power and toughness replaces what an older effect set")
    void levelBasePowerToughnessIsOrderedByTimestamp() {
        add(new GodheadOfAwe());
        Permanent student = add(new StudentOfWarfare());
        student.setCounterCount(CounterType.LEVEL, 2);

        assertThat(powerToughness(student)).isEqualTo("3/3");
    }

    @Test
    @DisplayName("A newer effect that sets base power and toughness replaces a level's")
    void newerSetterReplacesLevelBasePowerToughness() {
        Permanent student = add(new StudentOfWarfare());
        student.setCounterCount(CounterType.LEVEL, 2);
        add(new GodheadOfAwe());

        assertThat(powerToughness(student)).isEqualTo("1/1");
    }

    @Test
    @DisplayName("A creature that is black as long as there is threshold is a black creature for a boost")
    void conditionalColorIsSeenByLaterLayers() {
        add(new BadMoon());
        Permanent angel = add(new WaywardAngel());
        assertThat(powerToughness(angel)).isEqualTo("4/4");

        fillGraveyardForThreshold();

        assertThat(gqs.getEffectiveColors(gd, angel)).containsExactly(CardColor.BLACK);
        assertThat(powerToughness(angel)).isEqualTo("8/8");
    }

    @Test
    @DisplayName("An effect that makes a creature red replaces the black an older conditional ability gave it")
    void newerColorReplacesConditionalColor() {
        Permanent angel = add(new WaywardAngel());
        fillGraveyardForThreshold();
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new Incite()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castSorcery(player1, 0, angel.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectiveColors(gd, angel)).containsExactly(CardColor.RED);
    }

    @Test
    @DisplayName("Flying that comes with a conditional boost counts for a boost of creatures with flying")
    void keywordOfConditionalBoostIsSeenByLaterLayers() {
        add(new GravitationalShift());
        Permanent channeler = add(new DragonsRageChanneler());
        assertThat(powerToughness(channeler)).isEqualTo("-1/1");

        fillGraveyardForDelirium();

        assertThat(gqs.hasKeyword(gd, channeler, Keyword.FLYING)).isTrue();
        assertThat(powerToughness(channeler)).isEqualTo("5/3");
    }

    @Test
    @DisplayName("A creature that lost all abilities gets neither the keyword nor the boost of its conditional ability")
    void lostConditionalBoostDoesNotApply() {
        Permanent channeler = add(new DragonsRageChanneler());
        fillGraveyardForDelirium();
        assertThat(powerToughness(channeler)).isEqualTo("3/3");

        gd.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(), "Test", null, player2.getId(),
                new LosesAllAbilitiesEffect(Subjects.target(), Duration.UNTIL_END_OF_TURN), channeler.getId(), null, null,
                Duration.UNTIL_END_OF_TURN, 0));

        assertThat(gqs.hasKeyword(gd, channeler, Keyword.FLYING)).isFalse();
        assertThat(powerToughness(channeler)).isEqualTo("1/1");
    }

    static Stream<Arguments> changes() {
        return Stream.of(
                change("monstrous", Chillerpillar::new, Keyword.FLYING, (game, source, you, opponent) ->
                        source.setMonstrous(true)),
                change("renowned", GoblinGloryChaser::new, Keyword.MENACE, (game, source, you, opponent) ->
                        source.setRenowned(true)),
                change("devoured a creature", HellkiteHatchling::new, Keyword.FLYING, (game, source, you, opponent) ->
                        source.recordDevouredCreature(new GrizzlyBears())),
                change("was cast", TheTarrasque::new, Keyword.HASTE, (game, source, you, opponent) ->
                        source.setCast(true)),
                change("maximum speed", SwiftwingAssailant::new, Keyword.VIGILANCE, (game, source, you, opponent) ->
                        game.playerSpeeds.put(you, 4)),
                change("city's blessing", SkymarcherAspirant::new, Keyword.FLYING, (game, source, you, opponent) ->
                        game.playersWithCityBlessing.add(you)),
                change("enduring story", OriKeeperOfSongs::new, Keyword.VIGILANCE, (game, source, you, opponent) ->
                        game.playersWithEnduringStory.add(you)),
                change("completed dungeon", CloisterGargoyle::new, Keyword.FLYING, (game, source, you, opponent) ->
                        game.playersWhoCompletedDungeon.add(you)),
                change("emblem", BaneslayerAspirant::new, Keyword.FLYING, (game, source, you, opponent) ->
                        game.emblems.add(new Emblem(you, List.of(), new Levitation()))),
                change("empty library", LivingConundrum::new, Keyword.FLYING, (game, source, you, opponent) ->
                        game.playerDecks.get(you).clear()),
                change("opponent's poison counters", ApostleOfInvasion::new, Keyword.DOUBLE_STRIKE,
                        (game, source, you, opponent) -> game.playerPoisonCounters.put(opponent, 3)));
    }

    private static Arguments change(String name, Supplier<Card> card, Keyword keyword, Change change) {
        return argumentSet(name, card, keyword, change);
    }

    @ParameterizedTest
    @MethodSource("changes")
    @DisplayName("A conditional keyword appears as soon as its condition is true")
    void conditionalKeywordFollowsItsCondition(Supplier<Card> card, Keyword keyword, Change change) {
        Permanent source = add(card.get());
        assertThat(gqs.hasKeyword(gd, source, keyword)).isFalse();

        change.make(gd, source, player1.getId(), player2.getId());

        assertThat(gqs.hasKeyword(gd, source, keyword)).isTrue();
    }

    @Test
    @DisplayName("A keyword a creature has until it deals damage disappears as soon as it has dealt some")
    void conditionalKeywordEndsWithDamageDealt() {
        Permanent palladia = add(new PalladiaMorsTheRuiner());
        assertThat(gqs.hasKeyword(gd, palladia, Keyword.HEXPROOF)).isTrue();

        gd.permanentsThatHaveDealtDamage.add(palladia.getId());

        assertThat(gqs.hasKeyword(gd, palladia, Keyword.HEXPROOF)).isFalse();
    }
}
