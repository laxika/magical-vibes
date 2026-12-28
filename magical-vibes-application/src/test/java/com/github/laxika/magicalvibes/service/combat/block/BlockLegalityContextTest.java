package com.github.laxika.magicalvibes.service.combat.block;

import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;

import com.github.laxika.magicalvibes.model.effect.CantBeBlockedIfDefenderControlsMatchingPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;

import com.github.laxika.magicalvibes.model.effect.CantBlockSourceEffect;

import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;

import com.github.laxika.magicalvibes.cards.b.BlackKnight;
import com.github.laxika.magicalvibes.cards.c.CloudSprite;
import com.github.laxika.magicalvibes.cards.e.ElvenRiders;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.g.GoblinRaider;
import com.github.laxika.magicalvibes.cards.g.Graxiplon;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.ScatheZombies;
import com.github.laxika.magicalvibes.cards.s.SeveredLegion;
import com.github.laxika.magicalvibes.cards.s.ShuCavalry;
import com.github.laxika.magicalvibes.cards.s.StratusWalk;
import com.github.laxika.magicalvibes.cards.w.WallOfAir;
import com.github.laxika.magicalvibes.cards.w.WhiteKnight;
import com.github.laxika.magicalvibes.cards.z.ZodiacMonkey;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.TestCards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Rules-parity spec for the pairwise block-legality engine ({@code findBlockDenial} behind
 * {@link BlockLegalityContext}). Two layers of protection:
 *
 * <ul>
 *   <li>Per-rule behavioral tests pin the legality outcome AND the exact user-facing message
 *       for every denial reason, using real cards resolved through the engine.</li>
 *   <li>A parity matrix asserts that a shared (cached) context, fresh single-use contexts,
 *       and the message path all agree for every blocker × attacker pair — guarding the
 *       per-creature fact caches against cross-pair pollution and order dependence.</li>
 * </ul>
 */
@CardUsed({
        BlackKnight.class,
        CloudSprite.class,
        ElvenRiders.class,
        Forest.class,
        GiantSpider.class,
        GoblinRaider.class,
        GrizzlyBears.class,
        ScatheZombies.class,
        SeveredLegion.class,
        ShuCavalry.class,
        StratusWalk.class,
        WallOfAir.class,
        WhiteKnight.class,
        ZodiacMonkey.class
})
class BlockLegalityContextTest extends BaseCardTest {

    private Permanent attacking(Player player, Card card) {
        Permanent perm = addCreatureReady(player, card);
        perm.setAttacking(true);
        return perm;
    }

    private List<Permanent> defenderBattlefield() {
        return gd.playerBattlefields.get(player2.getId());
    }

    private Optional<String> reason(Permanent blocker, Permanent attacker) {
        return bls.getBlockingIllegalityReason(bls.createBlockLegalityContext(gd, defenderBattlefield()), blocker, attacker)
                .map(GameText::renderPublic);
    }

    @Test
    @CardUsed(com.github.laxika.magicalvibes.cards.d.DreadCharge.class)
    void temporaryRestrictionUsesCurrentControllerAndExpiresAtCleanup() {
        harness.castFromHand(player1, new com.github.laxika.magicalvibes.cards.d.DreadCharge(), "{3}{B}");
        harness.passBothPriorities();
        Permanent attacker = attacking(player1, new ScatheZombies());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        assertThat(reason(blocker, attacker)).isPresent();

        gd.playerBattlefields.get(player1.getId()).remove(attacker);
        gd.playerBattlefields.get(player2.getId()).add(attacker);
        assertThat(reason(blocker, attacker)).isEmpty();
        gd.playerBattlefields.get(player2.getId()).remove(attacker);
        gd.playerBattlefields.get(player1.getId()).add(attacker);

        harness.forceStep(com.github.laxika.magicalvibes.model.TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        assertThat(reason(blocker, attacker)).isEmpty();
    }

    // ===== Per-rule legality + exact message =====

    @Test
    @DisplayName("Flying attacker: ground creature denied with (flying) message, reach creature may block")
    void flyingEvasion() {
        Permanent sprite = attacking(player1, new CloudSprite());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        Permanent spider = addCreatureReady(player2, new GiantSpider());

        assertThat(reason(bears, sprite)).contains("Grizzly Bears cannot block Cloud Sprite (flying)");
        assertThat(reason(spider, sprite)).isEmpty();
    }

    @Test
    @DisplayName("A face-down blocker is named in the message only to the players who may look at it (CR 708.5, 708.6)")
    void faceDownBlockerIsNamedOnlyToItsController() {
        Permanent sprite = attacking(player1, new CloudSprite());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        bears.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        GameText reason = bls.getBlockingIllegalityReason(bls.createBlockLegalityContext(gd, defenderBattlefield()), bears, sprite).orElseThrow();

        assertThat(reason.renderFor(player2.getId())).isEqualTo("Grizzly Bears cannot block Cloud Sprite (flying)");
        assertThat(reason.renderFor(player1.getId()))
                .isEqualTo("a face-down permanent cannot block Cloud Sprite (flying)");
    }

    @Test
    @DisplayName("Horsemanship attacker: only horsemanship creatures may block")
    void horsemanshipEvasion() {
        Permanent cavalry = attacking(player1, new ShuCavalry());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        Permanent defenderCavalry = addCreatureReady(player2, new ShuCavalry());

        assertThat(reason(bears, cavalry)).contains("Grizzly Bears cannot block Shu Cavalry (horsemanship)");
        assertThat(reason(defenderCavalry, cavalry)).isEmpty();
    }

    @Test
    @DisplayName("Shadow creatures can block only creatures with shadow")
    void shadowEvasion() {
        Permanent shadowAttacker = attacking(player1, shadowCreature());
        Permanent normalBlocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent shadowBlocker = addCreatureReady(player2, shadowCreature());
        Permanent normalAttacker = attacking(player1, new GrizzlyBears());

        assertThat(reason(normalBlocker, shadowAttacker))
                .contains("Grizzly Bears cannot block Shadow Creature (shadow)");
        assertThat(reason(shadowBlocker, shadowAttacker)).isEmpty();
        assertThat(reason(shadowBlocker, normalAttacker))
                .contains("Shadow Creature cannot block Grizzly Bears (shadow)");
    }

    private Card shadowCreature() {
        Card card = new Card();
        card.setName("Shadow Creature");
        card.setType(CardType.CREATURE);
        card.setPower(2);
        card.setToughness(2);
        card.setKeywords(Set.of(Keyword.SHADOW));
        return card;
    }

    @Test
    @DisplayName("Fear attacker: non-black non-artifact denied, black creature may block")
    void fearEvasion() {
        Permanent legion = attacking(player1, new SeveredLegion());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        Permanent zombies = addCreatureReady(player2, new ScatheZombies());

        assertThat(reason(bears, legion)).contains("Grizzly Bears cannot block Severed Legion (fear)");
        assertThat(reason(zombies, legion)).isEmpty();
    }

    @Test
    @DisplayName("Blocker restricted to matching attackers (Cloud Sprite blocks only flyers)")
    void blockerLimitedToMatchingAttackers() {
        Permanent bears = attacking(player1, new GrizzlyBears());
        Permanent sprite = addCreatureReady(player2, new CloudSprite());

        assertThat(reason(sprite, bears)).contains("Cloud Sprite can only block creatures with flying");
    }

    @Test
    @DisplayName("An aura can impose the blocker's attacker restriction (Stratus Walk)")
    void auraImposesBlockerAttackerRestriction() {
        Permanent bears = attacking(player1, new GrizzlyBears());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());

        assertThat(reason(blocker, bears)).isEmpty();

        Permanent aura = harness.addToBattlefieldAndReturn(player2, new StratusWalk());
        aura.setAttachedTo(blocker.getId());

        assertThat(reason(blocker, bears)).contains("Grizzly Bears can only block creatures with flying");
    }

    @Test
    @DisplayName("Attacker blockable only by matching creatures (Elven Riders: flyers and Walls)")
    void attackerLimitedToMatchingBlockers() {
        Permanent riders = attacking(player1, new ElvenRiders());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        Permanent wall = addCreatureReady(player2, new WallOfAir());

        assertThat(reason(bears, riders)).contains("Elven Riders can only be blocked by creatures with flying or Walls");
        assertThat(reason(wall, riders)).isEmpty();
    }

    @Test
    @DisplayName("Landwalk: unblockable only while the defender controls a matching land")
    void landwalkEvasion() {
        Permanent monkey = attacking(player1, new ZodiacMonkey());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        assertThat(reason(bears, monkey)).isEmpty();

        harness.addToBattlefield(player2, new Forest());
        assertThat(reason(bears, monkey)).contains("Zodiac Monkey can't be blocked (forestwalk)");
    }

    @Test
    @CardUsed({Graxiplon.class, GrizzlyBears.class})
    @DisplayName("Shared-type defender condition is re-evaluated by pair legality")
    void sharedTypeDefenderCondition() {
        Permanent graxiplon = attacking(player1, new Graxiplon());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());

        assertThat(reason(blocker, graxiplon)).contains("Graxiplon can't be blocked");

        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        assertThat(reason(blocker, graxiplon)).isEmpty();
    }

    @Test
    @DisplayName("Protection: attacker with protection from white can't be blocked by a white creature")
    void protectionFromBlockerColor() {
        Permanent blackKnight = attacking(player1, new BlackKnight());
        Permanent whiteKnight = addCreatureReady(player2, new WhiteKnight());
        Permanent zombies = addCreatureReady(player2, new ScatheZombies());

        assertThat(reason(whiteKnight, blackKnight)).contains("White Knight cannot block Black Knight (protection)");
        assertThat(reason(zombies, blackKnight)).isEmpty();
    }

    @Test
    @DisplayName("Static \"can't block\" on the blocker")
    void blockerCantBlockStatic() {
        Permanent zombies = attacking(player1, new ScatheZombies());
        Permanent raider = addCreatureReady(player2, new GoblinRaider());

        assertThat(reason(raider, zombies)).contains("Goblin Raider can't block");
    }

    @Test
    @DisplayName("\"Can't block this turn\" flag on the blocker")
    void blockerCantBlockThisTurn() {
        Permanent zombies = attacking(player1, new ScatheZombies());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new CantBlockEffect(), bears.getId(), Duration.UNTIL_END_OF_TURN));

        assertThat(reason(bears, zombies)).contains("Grizzly Bears can't block this turn");
    }

    @Test
    @DisplayName("Per-attacker \"can't block that creature this turn\" restriction")
    void blockerCantBlockSpecificAttacker() {
        Permanent zombies = attacking(player1, new ScatheZombies());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new CantBlockSourceEffect(zombies.getId()), bears.getId(), Duration.UNTIL_END_OF_TURN));

        assertThat(reason(bears, zombies)).contains("Grizzly Bears can't block Scathe Zombies this turn");
        assertThat(reason(bears, zombies)).isPresent();

        Permanent otherAttacker = attacking(player1, new GrizzlyBears());
        assertThat(reason(bears, otherAttacker)).isEmpty();
    }

    @Test
    @DisplayName("\"Can't be blocked\" flag on the attacker")
    void attackerCantBeBlockedFlag() {
        Permanent zombies = attacking(player1, new ScatheZombies());
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new CantBeBlockedEffect(), zombies.getId(), Duration.UNTIL_END_OF_TURN));
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        assertThat(reason(bears, zombies)).contains("Scathe Zombies can't be blocked");
    }

    @Test
    @DisplayName("Until-end-of-turn defender-condition grant (snow landwalk): needs both the supertype and the subtype")
    void untilEndOfTurnDefenderConditionGrant() {
        Permanent zombies = attacking(player1, new ScatheZombies());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new GrantEffectEffect(new CantBeBlockedIfDefenderControlsMatchingPermanentEffect(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentHasSubtypePredicate(CardSubtype.FOREST),
                                new PermanentHasSupertypePredicate(CardSupertype.SNOW))), true), Subjects.target()),
                zombies.getId(), Duration.UNTIL_END_OF_TURN));

        // A plain Forest is the right subtype but not snow (CR 702.14c).
        harness.addToBattlefield(player2, new Forest());
        assertThat(reason(bears, zombies)).isEmpty();

        Permanent snowForest = harness.addToBattlefieldAndReturn(player2, new Forest());
        TestCards.mutableCard(snowForest).setSupertypes(EnumSet.of(CardSupertype.BASIC, CardSupertype.SNOW));
        assertThat(reason(bears, zombies)).contains("Scathe Zombies can't be blocked");

        // The grant is until end of turn only.
        gd.rulesEvents.occur(new TurnEvent.Cleanup(gd.activePlayerId));
        assertThat(reason(bears, zombies)).isEmpty();
    }

    // ===== Shared-context parity =====

    @Test
    @DisplayName("Shared context, fresh contexts, and the message path agree for every pair, in any query order")
    void sharedContextMatchesFreshContextForEveryPair() {
        List<Permanent> attackers = List.of(
                attacking(player1, new CloudSprite()),
                attacking(player1, new SeveredLegion()),
                attacking(player1, new ZodiacMonkey()),
                attacking(player1, new BlackKnight()),
                attacking(player1, new ElvenRiders()),
                attacking(player1, new ShuCavalry()),
                attacking(player1, new ScatheZombies()));
        // Flag-based restrictions so the matrix also exercises the non-card state paths
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new CantBeBlockedEffect(), attackers.get(6).getId(), Duration.UNTIL_END_OF_TURN));

        harness.addToBattlefield(player2, new Forest());
        List<Permanent> blockers = List.of(
                addCreatureReady(player2, new GiantSpider()),
                addCreatureReady(player2, new ScatheZombies()),
                addCreatureReady(player2, new WhiteKnight()),
                addCreatureReady(player2, new GrizzlyBears()),
                addCreatureReady(player2, new GoblinRaider()),
                addCreatureReady(player2, new WallOfAir()));
        // Flip an otherwise-legal pair via the per-attacker restriction (black blocker vs fear)
        gd.cantBlockSourceIds(blockers.get(1).getId()).add(attackers.get(1).getId());

        List<Permanent> defenderBattlefield = defenderBattlefield();
        BlockLegalityContext shared = bls.createBlockLegalityContext(gd, defenderBattlefield);

        int legalPairs = 0;
        int illegalPairs = 0;
        for (Permanent attacker : attackers) {
            for (Permanent blocker : blockers) {
                Optional<GameText> fresh = bls.getBlockingIllegalityReason(bls.createBlockLegalityContext(gd, defenderBattlefield), blocker, attacker);
                String pair = blocker.getCard().getName() + " blocking " + attacker.getCard().getName();

                assertThat(bls.canBlockAttacker(shared, blocker, attacker))
                        .as("shared-context boolean vs fresh message path: %s", pair)
                        .isEqualTo(fresh.isEmpty());
                assertThat(bls.getBlockingIllegalityReason(shared, blocker, attacker))
                        .as("shared-context message vs fresh message: %s", pair)
                        .isEqualTo(fresh);
                assertThat(bls.canBlockAttacker(gd, blocker, attacker, defenderBattlefield))
                        .as("legacy boolean form vs fresh message path: %s", pair)
                        .isEqualTo(fresh.isEmpty());

                if (fresh.isEmpty()) legalPairs++; else illegalPairs++;
            }
        }
        // The board must exercise both outcomes, or the parity sweep proves nothing
        assertThat(legalPairs).isPositive();
        assertThat(illegalPairs).isPositive();

        // A second shared context queried in reverse order must agree with the first —
        // guards the lazy per-creature caches against query-order dependence.
        BlockLegalityContext reversed = bls.createBlockLegalityContext(gd, defenderBattlefield);
        for (int a = attackers.size() - 1; a >= 0; a--) {
            for (int b = blockers.size() - 1; b >= 0; b--) {
                Permanent attacker = attackers.get(a);
                Permanent blocker = blockers.get(b);
                assertThat(bls.canBlockAttacker(reversed, blocker, attacker))
                        .as("reverse-order context: %s blocking %s",
                                blocker.getCard().getName(), attacker.getCard().getName())
                        .isEqualTo(bls.canBlockAttacker(shared, blocker, attacker));
            }
        }
    }

    @Test
    @DisplayName("computeLegalBlockPairs (shared-context production path) yields the per-pair matrix")
    void computeLegalBlockPairsUsesSharedContext() {
        Permanent sprite = attacking(player1, new CloudSprite());
        Permanent zombies = attacking(player1, new ScatheZombies());
        Permanent spider = addCreatureReady(player2, new GiantSpider());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        List<Permanent> attackerBattlefield = gd.playerBattlefields.get(player1.getId());
        List<Permanent> defenderBattlefield = defenderBattlefield();
        int spriteIdx = attackerBattlefield.indexOf(sprite);
        int zombiesIdx = attackerBattlefield.indexOf(zombies);
        int spiderIdx = defenderBattlefield.indexOf(spider);
        int bearsIdx = defenderBattlefield.indexOf(bears);

        CombatBlockService combatBlockService = GameTestEngineContext.get().getBean(CombatBlockService.class);
        Map<Integer, List<Integer>> pairs = combatBlockService.computeLegalBlockPairs(gd,
                List.of(spiderIdx, bearsIdx), List.of(spriteIdx, zombiesIdx),
                player2.getId(), player1.getId());

        assertThat(pairs.get(spiderIdx)).containsExactlyInAnyOrder(spriteIdx, zombiesIdx);
        assertThat(pairs.get(bearsIdx)).containsExactly(zombiesIdx);
    }
}
