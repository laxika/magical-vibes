package com.github.laxika.magicalvibes.layers;

import com.github.laxika.magicalvibes.cards.d.Dub;
import com.github.laxika.magicalvibes.cards.e.ElvishChampion;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KnightOfLostCauses;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.cards.m.Maro;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.cards.o.OzaiThePhoenixKing;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.UnspentMana;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService.LayeredBoardState;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.testutil.TestCards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Behavior tests for the per-{@code GameData} layered board cache (see
 * {@code agent-docs/LAYER_SYSTEM.md} "Board cache"): the finished {@code LayeredBoardState} is
 * memoized in {@code GameData.layeredBoardCache} and invalidated by a structural fingerprint of
 * every input the pass reads — so DIRECT mutations (test setups bypassing the engine's funnels)
 * must invalidate it, and AI simulation copies must start with a cold cache that never leaks
 * back into the real game's.
 */
class LayeredBoardCacheTest extends BaseCardTest {

    private Permanent add(Player player, Card card) {
        card.setOwnerId(player.getId());
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        gd.playerBattlefields.get(player.getId()).add(perm);
        return perm;
    }

    @Test
    void unchangedBoardReusesTheCachedEntryAcrossQueries() {
        add(player1, new GloriousAnthem());
        Permanent bear = add(player1, new GrizzlyBears());

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(3);
        Object cachedAfterFirstQuery = gd.layeredBoardCache;
        assertThat(cachedAfterFirstQuery).isNotNull();

        assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(3);
        assertThat(gd.layeredBoardCache).isSameAs(cachedAfterFirstQuery);
    }

    @Test
    void directBattlefieldListMutationInvalidates() {
        Permanent bear = add(player1, new GrizzlyBears());
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);

        Permanent anthem = add(player1, new GloriousAnthem());
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(3);

        gd.playerBattlefields.get(player1.getId()).remove(anthem);
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);
    }

    @Test
    void newSubtypeGrantInvalidates() {
        // The Elf lord's filter verdict lives in the cached board — a new floating subtype grant
        // on the bear must invalidate it, or the bear would keep missing the lord's boost.
        add(player1, new ElvishChampion());
        Permanent bear = add(player1, new GrizzlyBears());
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, bear, Keyword.FORESTWALK)).isFalse();

        PermanentGrants.subtype(gd, bear, CardSubtype.ELF);
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bear, Keyword.FORESTWALK)).isTrue();
    }

    @Test
    void directMutableCardFieldMutationInvalidates() {
        add(player1, new ElvishChampion());
        Permanent bear = add(player1, new GrizzlyBears());
        Card mutableBear = TestCards.mutableCard(bear);

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, bear, Keyword.FORESTWALK)).isFalse();

        mutableBear.setSubtypes(List.of(CardSubtype.ELF));

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bear, Keyword.FORESTWALK)).isTrue();
    }

    @Test
    void abilityAddedInPlaceToAnUnfrozenCardInvalidates() {
        // Only an unfrozen card is hashed beyond its identity, so an ability baked into one in
        // place (a clone's "except it has ..." runtime copy) must still invalidate the board.
        Permanent bear = add(player1, new GrizzlyBears());
        Card mutableBear = TestCards.mutableCard(bear);
        assertThat(gqs.hasKeyword(gd, bear, Keyword.FLYING)).isFalse();

        mutableBear.addStaticEffect(new GrantKeywordEffect(Keyword.FLYING, Subjects.source()));

        assertThat(gqs.hasKeyword(gd, bear, Keyword.FLYING)).isTrue();
    }

    @Test
    void abilityReplacedInPlaceOnAnUnfrozenCardInvalidates() {
        // The card keeps the same number of abilities, so only their identities show the change.
        Permanent bear = add(player1, new GrizzlyBears());
        Card mutableBear = TestCards.mutableCard(bear);
        mutableBear.addStaticEffect(new GrantKeywordEffect(Keyword.FLYING, Subjects.source()));
        assertThat(gqs.hasKeyword(gd, bear, Keyword.FLYING)).isTrue();

        mutableBear.removeEffectsIf(GrantKeywordEffect.class::isInstance);
        mutableBear.addStaticEffect(new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.source()));

        assertThat(gqs.hasKeyword(gd, bear, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, bear, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    void swappingInAnotherFrozenCardInvalidates() {
        // A frozen card is hashed by identity alone, which is exactly what an L1 copy swap changes.
        Permanent bear = add(player1, new GrizzlyBears());
        assertThat(gqs.hasEffectiveSubtype(gd, bear, CardSubtype.ELF)).isFalse();

        Card champion = new ElvishChampion();
        champion.freeze();
        bear.setCard(champion);

        assertThat(gqs.hasEffectiveSubtype(gd, bear, CardSubtype.ELF)).isTrue();
    }

    @Test
    void directAttachmentMutationInvalidates() {
        Permanent bear = add(player1, new GrizzlyBears());
        Permanent dub = add(player1, new Dub());
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, bear, Keyword.FIRST_STRIKE)).isFalse();

        dub.setAttachedTo(bear.getId());
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, bear, Keyword.FIRST_STRIKE)).isTrue();
    }

    @Test
    void floatingEffectAddAndExpiryInvalidate() {
        Permanent bear = add(player1, new GrizzlyBears());
        assertThat(gqs.hasKeyword(gd, bear, Keyword.FLYING)).isFalse();

        gd.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(), "Test Grant",
                null, player1.getId(), new GrantKeywordEffect(Keyword.FLYING, Subjects.target()),
                bear.getId(), null, null, Duration.UNTIL_END_OF_TURN, 0));
        assertThat(gqs.hasKeyword(gd, bear, Keyword.FLYING)).isTrue();

        gd.rulesEvents.occur(new TurnEvent.Cleanup(gd.activePlayerId));
        assertThat(gqs.hasKeyword(gd, bear, Keyword.FLYING)).isFalse();
    }

    @Test
    void conditionalStaticGrantsToggleWhenLifeTotalInvalidatesTheBoard() {
        Permanent ascendant = add(player1, new com.github.laxika.magicalvibes.cards.s.SerraAscendant());

        gd.playerLifeTotals.put(player1.getId(), 30);
        assertThat(gqs.hasKeyword(gd, ascendant, Keyword.FLYING)).isTrue();
        assertThat(gqs.getEffectivePower(gd, ascendant)).isEqualTo(6);
        Object cachedBoard = gd.layeredBoardCache;
        assertThat(cachedBoard).isNotNull();

        gd.playerLifeTotals.put(player1.getId(), 20);
        assertThat(gqs.hasKeyword(gd, ascendant, Keyword.FLYING)).isFalse();
        assertThat(gqs.getEffectivePower(gd, ascendant)).isEqualTo(1);
        assertThat(gd.layeredBoardCache).isNotSameAs(cachedBoard);
    }

    @Test
    void simulationCopyStartsColdAndNeverSharesTheCache() {
        add(player1, new GloriousAnthem());
        Permanent bear = add(player1, new GrizzlyBears());
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(3);
        Object realGameCache = gd.layeredBoardCache;
        assertThat(realGameCache).isNotNull();

        GameData copy = gd.simulationCopy();
        assertThat(copy.layeredBoardCache).isNull();

        // Diverge the copy: the anthem dies in the simulation only.
        copy.playerBattlefields.get(player1.getId())
                .removeIf(p -> p.getCard().getName().equals("Glorious Anthem"));
        Permanent copiedBear = copy.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getId().equals(bear.getId()))
                .findFirst().orElseThrow();

        assertThat(gqs.getEffectivePower(copy, copiedBear)).isEqualTo(2);
        assertThat(copy.layeredBoardCache).isNotSameAs(realGameCache);

        // The real game still sees the anthem and still serves its own cache.
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(3);
        assertThat(gd.layeredBoardCache).isSameAs(realGameCache);
    }

    /** Runs {@code query} as though the card at {@code handIndex} had left {@code player}'s hand, as a spell is priced. */
    private <T> T withoutHandCard(Player player, int handIndex, Supplier<T> query) {
        List<Card> left = new ArrayList<>(LayerSystemService.handOf(gd, player.getId()));
        left.remove(handIndex);
        return gqs.withHand(gd, player.getId(), left, query);
    }

    @Test
    @DisplayName("An assumed hand is seen by every question asked under it, and only by those")
    void anAssumedHandIsSeenOnlyInsideItsPass() {
        Permanent maro = add(player1, new Maro());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        List<Card> live = gd.playerHands.get(player1.getId());

        gqs.withQueryScope(gd, () -> {
            assertThat(gqs.getEffectivePower(gd, maro)).isEqualTo(3);
            Object cache = gd.layeredBoardCache;

            int left = withoutHandCard(player1, 0, () -> {
                assertThat(gqs.getEffectivePower(gd, maro)).isEqualTo(2);
                assertThat(gqs.<Integer>withQueryScope(gd, () -> gqs.getEffectivePower(gd, maro))).isEqualTo(2);
                assertThat(LayerSystemService.handOf(gd, player2.getId())).hasSize(1);
                withoutHandCard(player2, 0, () -> withoutHandCard(player1, 0, () -> {
                    assertThat(gqs.getEffectivePower(gd, maro)).isEqualTo(1);
                    assertThat(LayerSystemService.handOf(gd, player2.getId())).isEmpty();
                    return null;
                }));
                return gqs.getEffectivePower(gd, maro);
            });

            assertThat(left).isEqualTo(2);
            assertThat(gqs.getEffectivePower(gd, maro)).isEqualTo(3);
            assertThat(gd.layeredBoardCache).isSameAs(cache);
            return null;
        });
        assertThat(gd.playerHands.get(player1.getId())).isSameAs(live).hasSize(3);
    }

    @Test
    @DisplayName("An assumed hand without a scope around it leaves the cached board alone, warm or cold")
    void anAssumedHandNeverFillsTheCache() {
        Permanent maro = add(player1, new Maro());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        gd.layeredBoardCache = null;
        assertThat(withoutHandCard(player1, 0, () -> gqs.getEffectivePower(gd, maro)).intValue()).isEqualTo(1);
        assertThat(gd.layeredBoardCache).isNull();

        assertThat(gqs.getEffectivePower(gd, maro)).isEqualTo(2);
        Object cache = gd.layeredBoardCache;
        assertThat(withoutHandCard(player1, 0, () -> gqs.getEffectivePower(gd, maro)).intValue()).isEqualTo(1);
        assertThat(gd.layeredBoardCache).isSameAs(cache);
    }

    @Test
    @DisplayName("An exception under an assumed hand ends the assumption")
    void anExceptionEndsAnAssumedHand() {
        Permanent maro = add(player1, new Maro());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        gqs.withQueryScope(gd, () -> {
            LayerSystemService.Pass scope = LayerSystemService.activePass();
            assertThatThrownBy(() -> withoutHandCard(player1, 0, () -> {
                throw new IllegalStateException("in the middle");
            })).hasMessage("in the middle");
            assertThat(LayerSystemService.activePass()).isSameAs(scope);
            assertThat(gqs.getEffectivePower(gd, maro)).isEqualTo(2);
            return null;
        });
        assertThat(LayerSystemService.activePass()).isNull();
        assertThat(LayerSystemService.handOf(gd, player1.getId())).isSameAs(gd.playerHands.get(player1.getId()));
    }

    @Test
    @DisplayName("An assumed hand is neither another game's nor another thread's")
    void anAssumedHandIsOfOneGameAndThread() throws Exception {
        Permanent maro = add(player1, new Maro());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        GameData copy = gd.simulationCopy();
        Permanent copiedMaro = copy.playerBattlefields.get(player1.getId()).getLast();
        ExecutorService other = Executors.newSingleThreadExecutor();
        try {
            withoutHandCard(player1, 0, () -> {
                assertThat(gqs.getEffectivePower(copy, copiedMaro)).isEqualTo(2);
                gqs.withQueryScope(copy, () -> {
                    assertThat(gqs.getEffectivePower(gd, maro)).isEqualTo(1);
                    return null;
                });
                assertThat(CompletableFuture.supplyAsync(() -> gqs.getEffectivePower(gd, maro), other).join())
                        .isEqualTo(2);
                return null;
            });
        } finally {
            other.shutdownNow();
        }
    }

    @Test
    void freshPassesInOneScopeOverTheSamePreviewedStateShareOneBoard() {
        add(player1, new GloriousAnthem());
        Permanent bear = add(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        gqs.withQueryScope(gd, () -> {
            LayeredBoardState first = withoutHandCard(player1, 0, () -> LayerSystemService.activePass().board());
            LayeredBoardState second = withoutHandCard(player1, 1, () -> LayerSystemService.activePass().board());
            assertThat(second).isSameAs(first);
            assertThat(withoutHandCard(player1, 1, () -> gqs.getEffectivePower(gd, bear))).isEqualTo(3);
            return null;
        });
    }

    @Test
    @DisplayName("A permanent judged as it enters is in the layers and found by its id, but on no battlefield")
    void anEnteringPermanentIsAppliedButNotCounted() {
        Permanent bear = add(player1, new GrizzlyBears());
        Permanent march = add(player2, new MarchOfTheMachines());
        Permanent entering = new Permanent(new MindStone());

        gqs.withQueryScope(gd, () -> {
            assertThat(gqs.isCreature(gd, bear)).isTrue();
            Object cache = gd.layeredBoardCache;
            gqs.withEnteringPermanent(gd, player1.getId(), entering, () -> {
                assertThat(gqs.isCreature(gd, entering)).isTrue();
                assertThat(gqs.findPermanentById(gd, entering.getId())).isSameAs(entering);
                assertThat(gqs.findPermanentController(gd, entering.getId())).isEqualTo(player1.getId());
                assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(bear);
                return null;
            });
            assertThat(gqs.findPermanentById(gd, entering.getId())).isNull();
            assertThat(gd.layeredBoardCache).isSameAs(cache);
            return null;
        });
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(march);
    }

    @Test
    @DisplayName("Judging an entering permanent leaves the cached board alone, and an exception ends the judging")
    void judgingAnEnteringPermanentLeavesTheCacheAlone() {
        Permanent bear = add(player1, new GrizzlyBears());
        Permanent entering = new Permanent(new GloriousAnthem());

        gd.layeredBoardCache = null;
        assertThatThrownBy(() -> gqs.withEnteringPermanent(gd, player1.getId(), entering, () -> {
            throw new IllegalStateException("in the middle");
        })).hasMessage("in the middle");

        assertThat(gd.layeredBoardCache).isNull();
        assertThat(LayerSystemService.activePass()).isNull();
        assertThat(gqs.findPermanentById(gd, entering.getId())).isNull();
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);
    }

    @Test
    @DisplayName("An entering permanent's pass answers board-wide questions itself, not from the scope's memo")
    void anEnteringPermanentsPassAnswersBoardWideQuestionsItself() {
        Permanent mindStone = add(player1, new MindStone());

        gqs.withQueryScope(gd, () -> {
            assertThat(gqs.isCreature(gd, mindStone)).isFalse();
            boolean underMarch = gqs.withEnteringPermanent(gd, player1.getId(),
                    new Permanent(new MarchOfTheMachines()), () -> gqs.isCreature(gd, mindStone));
            assertThat(underMarch).isTrue();
            assertThat(gqs.isCreature(gd, mindStone)).isFalse();
            return null;
        });
    }

    @Test
    @DisplayName("Unspent mana calls for a new board only while a permanent's ability asks about it")
    void unspentManaMattersOnlyToAPermanentThatReadsIt() {
        add(player1, new GrizzlyBears());
        gqs.computeStaticBonus(gd, gd.playerBattlefields.get(player1.getId()).getFirst());
        Object board = gd.layeredBoardCache;

        harness.addMana(player1, ManaColor.RED, 1);
        gqs.computeStaticBonus(gd, gd.playerBattlefields.get(player1.getId()).getFirst());
        assertThat(gd.layeredBoardCache).isSameAs(board);

        Permanent ozai = add(player1, new OzaiThePhoenixKing());
        assertThat(gqs.hasKeyword(gd, ozai, Keyword.FLYING)).isFalse();
        harness.addMana(player1, ManaColor.RED, 5);
        assertThat(gqs.hasKeyword(gd, ozai, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Being way behind earlier in the turn calls for a new board only while an ability asks about it")
    void wayBehindMattersOnlyToAPermanentThatReadsIt() {
        Permanent bears = add(player1, new GrizzlyBears());
        gqs.computeStaticBonus(gd, bears);
        Object board = gd.layeredBoardCache;
        gd.turnRecords.playersWhoWereWayBehind.add(player1.getId());
        gqs.computeStaticBonus(gd, bears);
        assertThat(gd.layeredBoardCache).isSameAs(board);

        gd.turnRecords.playersWhoWereWayBehind.clear();
        Permanent knight = add(player1, new KnightOfLostCauses());
        assertThat(gqs.hasKeyword(gd, knight, Keyword.INDESTRUCTIBLE)).isFalse();
        gd.turnRecords.playersWhoWereWayBehind.add(player1.getId());
        assertThat(gqs.hasKeyword(gd, knight, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("A condition on unspent mana in an ability given to a permanent is refused")
    void grantedAbilityReadingUnspentManaIsRefused() {
        assumeTrue(Boolean.getBoolean("verifyConditionBoardStability"),
                "test JVMs run with -DverifyConditionBoardStability=true");
        Card granter = new GrizzlyBears();
        granter.addStaticEffect(new GrantEffectEffect(new ConditionalEffect(
                AmountComparison.atLeast(UnspentMana.ofAnyKind(), 6),
                new GrantKeywordEffect(Keyword.FLYING, Subjects.source())), Subjects.source()));
        Permanent bears = add(player1, granter);

        assertThatThrownBy(() -> gqs.hasKeyword(gd, bears, Keyword.FLYING))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Only the pass applies L6_ABILITIES");
    }

    @Test
    @DisplayName("A static ability a card perpetually gained applies in layer 6 like a printed one")
    void perpetualStaticAbilityGivesOthersKeywords() {
        Permanent lord = add(player1, new GrizzlyBears());
        Permanent other = add(player1, new GrizzlyBears());
        gd.grantPerpetualAbility(lord.getOriginalCard().getId(), StaticAbility.of(
                new GrantKeywordEffect(Keyword.FLYING, Subjects.otherCreaturesYouControl())));

        assertThat(gqs.hasKeyword(gd, other, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, lord, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("A static ability a permanent gains until end of turn gives the permanent itself what it names")
    void gainedStaticAbilityNamesItsOwnSource() {
        Permanent bears = add(player1, new GrizzlyBears());
        Permanent other = add(player1, new GrizzlyBears());
        gd.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(), "Grizzly Bears", bears.getId(),
                player1.getId(), new GrantStaticEffectToSourceEffect(new GrantEffectEffect(
                        new GrantKeywordEffect(Keyword.FLYING, Subjects.source()), Subjects.source())),
                bears.getId(), null, null, Duration.UNTIL_END_OF_TURN, 0));

        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, other, Keyword.FLYING)).isFalse();
    }
}
