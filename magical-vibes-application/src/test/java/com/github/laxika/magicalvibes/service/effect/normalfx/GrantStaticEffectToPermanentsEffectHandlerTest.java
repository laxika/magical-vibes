package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CantHaveOrGainKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSupertypeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseSupertypeEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Forest.class, GrizzlyBears.class, HillGiant.class})
class GrantStaticEffectToPermanentsEffectHandlerTest extends BaseCardTest {

    /** A change to a permanent, and how to tell that a creature has it. */
    record Change(String name, CardEffect effect) {
        @Override
        public String toString() {
            return name;
        }
    }

    static Stream<Change> changes() {
        return Stream.of(
                new Change("becomes a Frog", GrantSubtypeEffect.becomes(CardSubtype.FROG)),
                new Change("becomes a Frog in addition", GrantSubtypeEffect.adds(CardSubtype.FROG)),
                new Change("becomes an artifact in addition", GrantCardTypeEffect.adds(CardType.ARTIFACT)),
                new Change("becomes legendary", GrantSupertypeEffect.adds(CardSupertype.LEGENDARY)));
    }

    private boolean has(Permanent permanent, Change change) {
        return switch (change.effect()) {
            case GrantSubtypeEffect grant -> gqs.hasEffectiveSubtype(gd, permanent, grant.subtype());
            case GrantCardTypeEffect grant -> gqs.isArtifact(gd, permanent);
            case GrantSupertypeEffect grant -> gqs.hasEffectiveSupertype(gd, permanent, grant.supertype());
            default -> throw new IllegalArgumentException(change.name());
        };
    }

    private void resolve(CardEffect effect, UUID targetId, UUID sourcePermanentId) {
        StackEntry entry = TestStackDoor.triggered(new GrizzlyBears(), player1.getId(), "Test", List.of(effect),
                targetId, sourcePermanentId);
        harness.inMutationScope(() -> GameTestEngineContext.get()
                .getBean(GrantStaticEffectToPermanentsEffectHandler.class).resolve(gd, entry, effect));
    }

    private void leavesTheBattlefield(Permanent permanent) {
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(PermanentRemovalService.class)
                .removePermanentToGraveyard(gd, permanent));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("changes")
    @DisplayName("A set is fixed as the effect begins: a later creature isn't in it, one that changes controller stays in it")
    void setIsLockedIn(Change change) {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent theirs = addCreatureReady(player2, new HillGiant());

        resolve(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(change.effect(), Subjects.creaturesYouControl()),
                null, null);
        Permanent later = addCreatureReady(player1, new HillGiant());
        gd.playerBattlefields.get(player1.getId()).remove(bears);
        gd.playerBattlefields.get(player2.getId()).add(bears);

        assertThat(has(bears, change)).isTrue();
        assertThat(has(theirs, change)).isFalse();
        assertThat(has(later, change)).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("changes")
    @DisplayName("A permanent that left and returned is a new object the change doesn't apply to, whatever the subject and duration")
    void returnedPermanentIsANewObject(Change change) {
        for (PermanentSubject subject : List.of(Subjects.target(), Subjects.source(), Subjects.creaturesYouControl())) {
            for (Duration duration : List.of(Duration.UNTIL_END_OF_TURN, Duration.PERMANENT)) {
                Permanent bears = addCreatureReady(player1, new GrizzlyBears());
                resolve(new GrantStaticEffectToPermanentsEffect(change.effect(), subject, duration), bears.getId(),
                        bears.getId());
                assertThat(has(bears, change)).isTrue();

                leavesTheBattlefield(bears);
                Permanent returned = addCreatureReady(player1, bears.getOriginalCard());

                assertThat(has(returned, change)).as("%s for %s", subject, duration).isFalse();
                leavesTheBattlefield(returned);
            }
        }
    }

    @Test
    @DisplayName("A change of types floats as it is and survives losing all abilities")
    void typesAreNoAbility() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        changes().forEach(change -> resolve(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(change.effect(),
                Subjects.target()), bears.getId(), null));

        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, bears);

        changes().forEach(change -> assertThat(has(bears, change)).as(change.name()).isTrue());
    }

    @Test
    @DisplayName("Subtype changes apply in timestamp order: a later \"becomes\" replaces earlier types, a later addition is kept")
    void subtypesApplyInTimestampOrder() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        resolve(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantSubtypeEffect.adds(CardSubtype.GOD),
                Subjects.target()), bears.getId(), null);
        resolve(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantSubtypeEffect.becomes(CardSubtype.DRAGON),
                Subjects.target()), bears.getId(), null);
        resolve(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantSubtypeEffect.adds(CardSubtype.ILLUSION),
                Subjects.target()), bears.getId(), null);

        assertThat(gqs.getEffectiveSubtypes(gd, bears))
                .containsExactlyInAnyOrder(CardSubtype.DRAGON, CardSubtype.ILLUSION);
    }

    @Test
    @DisplayName("The newest supertype change decides, and what the client is shown agrees")
    void supertypesApplyInTimestampOrder() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());

        resolve(new GrantStaticEffectToPermanentsEffect(GrantSupertypeEffect.adds(CardSupertype.SNOW),
                Subjects.target()), forest.getId(), null);
        assertThat(gqs.hasEffectiveSupertype(gd, forest, CardSupertype.SNOW)).isTrue();
        assertThat(gqs.computeStaticBonus(gd, forest).grantedSupertypes()).containsExactly(CardSupertype.SNOW);

        resolve(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(new LoseSupertypeEffect(CardSupertype.SNOW),
                Subjects.target()), forest.getId(), null);
        assertThat(gqs.hasEffectiveSupertype(gd, forest, CardSupertype.SNOW)).isFalse();
        assertThat(gqs.hasEffectiveSupertype(gd, forest, CardSupertype.BASIC)).isTrue();
        assertThat(gqs.computeStaticBonus(gd, forest).grantedSupertypes()).isEmpty();

        resolve(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantSupertypeEffect.adds(CardSupertype.SNOW),
                Subjects.target()), forest.getId(), null);
        assertThat(gqs.hasEffectiveSupertype(gd, forest, CardSupertype.SNOW)).isTrue();
    }

    @Test
    @DisplayName("A supertype given until end of turn is still known of a permanent that has left the battlefield")
    void departedPermanentKeepsItsSupertype() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        resolve(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantSupertypeEffect.adds(CardSupertype.LEGENDARY),
                Subjects.target()), bears.getId(), null);

        gd.playerBattlefields.get(player1.getId()).remove(bears);

        assertThat(gqs.hasEffectiveSupertype(gd, bears, CardSupertype.LEGENDARY)).isTrue();
    }

    @Test
    @DisplayName("One card's change on several creatures counts once for each of them")
    void sharedChangeCountsOncePerPermanent() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new HillGiant());
        addCreatureReady(player1, new HillGiant());

        resolve(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantSubtypeEffect.adds(CardSubtype.WEREWOLF),
                Subjects.creaturesYouControl()), null, null);

        assertThat(gqs.computeStaticBonus(gd, bears).grantedSubtypes()).containsExactly(CardSubtype.WEREWOLF);
        assertThat(gameLogContains("affects 3 permanent(s): each becomes a Werewolf in addition to its other types "
                + "until end of turn.")).isTrue();
    }

    @Test
    @DisplayName("A duration that tracks the source begins only while the source is on the battlefield")
    void sourceTrackingDurationNeedsTheSource() {
        Permanent source = addCreatureReady(player1, new HillGiant());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        var grant = new GrantStaticEffectToPermanentsEffect(GrantSubtypeEffect.becomes(CardSubtype.TREASURE),
                Subjects.target(), Duration.WHILE_SOURCE_REMAINS);

        resolve(grant, bears.getId(), UUID.randomUUID());
        assertThat(gd.floatingEffectsOnPermanent(bears.getId(), GrantSubtypeEffect.class)).isEmpty();

        resolve(grant, bears.getId(), source.getId());
        assertThat(gd.floatingEffectsOnPermanent(bears.getId(), GrantSubtypeEffect.class)).singleElement()
                .extracting(FloatingContinuousEffect::sourcePermanentId).isEqualTo(source.getId());
    }

    @Test
    @DisplayName("\"For as long as it has a counter\" needs the counter as it begins and ends for good with the last one")
    void lastsWhileTheCounterRemains() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        var grant = GrantStaticEffectToPermanentsEffect.whileCounterRemains(
                new GrantKeywordEffect(Keyword.FLYING, Subjects.target()), Subjects.target(), CounterType.DIVINITY);

        resolve(grant, bears.getId(), null);
        assertThat(gd.floatingEffectsOnPermanent(bears.getId(), GrantKeywordEffect.class)).isEmpty();

        bears.setCounterCount(CounterType.DIVINITY, 1);
        resolve(grant, bears.getId(), null);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();

        bears.setCounterCount(CounterType.DIVINITY, 0);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("A target is a creature for a creature type and any permanent otherwise; a targeted player's set targets the player")
    void declaresItsTarget() {
        CardEffect frog = GrantSubtypeEffect.becomes(CardSubtype.FROG);
        assertThat(new GrantStaticEffectToPermanentsEffect(frog, Subjects.target()).targetSpec())
                .isEqualTo(TargetSpec.benign(TargetPredicates.creature()));
        assertThat(new GrantStaticEffectToPermanentsEffect(frog, Subjects.target()).onAnyPermanent().targetSpec())
                .isEqualTo(TargetSpec.benign(TargetPredicates.permanent()));
        assertThat(new GrantStaticEffectToPermanentsEffect(GrantSubtypeEffect.becomes(CardSubtype.TREASURE),
                Subjects.target()).targetSpec()).isEqualTo(TargetSpec.benign(TargetPredicates.permanent()));
        assertThat(new GrantStaticEffectToPermanentsEffect(new LoseSupertypeEffect(CardSupertype.SNOW),
                Subjects.target()).targetSpec()).isEqualTo(TargetSpec.benign(TargetPredicates.permanent()));
        assertThat(new GrantStaticEffectToPermanentsEffect(frog, Subjects.creaturesTargetPlayerControls())
                .targetSpec()).isEqualTo(TargetSpec.benign(TargetPredicates.player()));
        assertThat(new GrantStaticEffectToPermanentsEffect(frog, Subjects.creaturesYouControl()).targetSpec())
                .isEqualTo(TargetSpec.NONE);
    }

    @Test
    @DisplayName("The change is about the permanent it is on; its own subject naming others is refused")
    void refusesAChangeWithItsOwnSubject() {
        assertThatThrownBy(() -> new GrantStaticEffectToPermanentsEffect(
                new GrantSubtypeEffect(CardSubtype.FROG, Subjects.allCreatures()), Subjects.target()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("\"Can't have\" a keyword is no ability: it takes the keyword from the creatures there now and outlives their losing all abilities")
    void cantHaveKeywordIsLockedInAndNoAbility() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        resolve(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(new CantHaveOrGainKeywordEffect(Keyword.FLYING),
                Subjects.creaturesYouControl()), null, null);
        Permanent later = addCreatureReady(player1, new HillGiant());
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, bears);
        PermanentGrants.keywordsUntilEndOfTurn(gd, bears, Set.of(Keyword.FLYING));
        PermanentGrants.keywordsUntilEndOfTurn(gd, later, Set.of(Keyword.FLYING));

        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, later, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("A keyword the creature can't have isn't given to it, not even for once the restriction ends (CR 113.11)")
    void keywordItCantHaveIsNotGiven() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.DIVINITY, 1);
        resolve(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(new CantHaveOrGainKeywordEffect(Keyword.FLYING),
                Subjects.creaturesYouControl()), null, null);
        resolve(GrantStaticEffectToPermanentsEffect.whileCounterRemains(
                new GrantKeywordEffect(Keyword.FLYING, Subjects.target()), Subjects.target(), CounterType.DIVINITY),
                bears.getId(), null);

        assertThat(gd.floatingEffectsOnPermanent(bears.getId(), GrantKeywordEffect.class)).isEmpty();
    }

    @Test
    @DisplayName("An ability is refused: gaining one is another effect")
    void refusesAnAbility() {
        assertThatThrownBy(() -> new GrantStaticEffectToPermanentsEffect(new CantBlockEffect(), Subjects.target()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GrantStaticEffectToPermanentsEffect(
                new GrantKeywordEffect(Keyword.FLYING, Subjects.target()), Subjects.target()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
