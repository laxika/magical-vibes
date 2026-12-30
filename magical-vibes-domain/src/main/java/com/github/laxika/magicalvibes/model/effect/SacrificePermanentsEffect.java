package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.List;
import java.util.Objects;

/**
 * "[Players] sacrifice [count] [permanents]": each player the {@link PlayerSubject} names ({@code you()},
 * {@code targetPlayer()}, {@code eachPlayer()}, {@code defendingPlayer()}, ...) chooses that many of the permanents they
 * control matching the filter, in APNAP order, and then all of them are sacrificed together (CR 101.4). A player with no
 * more than that many sacrifices them all unasked.
 *
 * <p>The effect only says what is sacrificed: its {@link #followingSteps}, the choice and the sacrifice, do it. The
 * SACRIFICE step result says what was sacrificed, for the steps after it: "if you do"
 * ({@code HappenedThisWay.sacrificed()}), "that many" ({@code new AmountThisWay(StepKind.SACRIFICE)}), "the sacrificed creature's
 * power" ({@code AmountThisWay.sacrificedPower()}).
 *
 * <p>Example: "Each player sacrifices five lands." →
 * {@code new SacrificePermanentsEffect(5, new PermanentIsLandPredicate(), Subjects.eachPlayer())}
 *
 * @param count     number of permanents to sacrifice
 * @param filter    which permanents are eligible
 * @param player    who sacrifices; declares a benign player target only for {@code targetPlayer()}
 * @param countPerSacrificingPlayer when {@code true} the count is evaluated once per sacrificing
 *                                  player, with player-relative scopes ({@code CountScope.CONTROLLER})
 *                                  reading that player's own permanents instead of the spell's
 *                                  controller — "each player sacrifices … for each white permanent
 *                                  <em>they</em> control" (Omen of Fire)
 * @param upToCount when {@code true}, the one sacrificing player chooses how many of the matching
 *                  permanents to sacrifice, from none up to {@code count} ("sacrifice any number of
 *                  artifacts", {@link #anyNumber}); always asked, even with one candidate
 */
public record SacrificePermanentsEffect(DynamicAmount count, PermanentPredicate filter,
        PlayerSubject player, boolean countPerSacrificingPlayer, boolean upToCount)
        implements CardEffect {

    public SacrificePermanentsEffect {
        Objects.requireNonNull(player, "player");
        if (upToCount && player instanceof PlayerSubject.Each) {
            throw new IllegalArgumentException("An up-to-count sacrifice is one player's choice");
        }
    }

    /**
     * "Sacrifice any number of [filter]": {@code player} chooses any number of the matching permanents they
     * control, none included, and sacrifices them together. "Draw that many cards" after it reads
     * {@code AmountThisWay(StepKind.SACRIFICE)}.
     */
    public static SacrificePermanentsEffect anyNumber(PermanentPredicate filter, PlayerSubject player) {
        return new SacrificePermanentsEffect(new Fixed(Integer.MAX_VALUE), filter, player, false, true);
    }

    /**
     * "Sacrifice up to {@code count} [filter]": as {@link #anyNumber}, at most {@code count} of them ("you may sacrifice
     * up to three Zombies", Ravenous Rotbelly).
     */
    public static SacrificePermanentsEffect upTo(int count, PermanentPredicate filter, PlayerSubject player) {
        return new SacrificePermanentsEffect(new Fixed(count), filter, player, false, true);
    }

    /** Count evaluated once, from the spell's controller's perspective. */
    public SacrificePermanentsEffect(DynamicAmount count, PermanentPredicate filter,
            PlayerSubject player) {
        this(count, filter, player, false, false);
    }

    /** Count evaluated separately for each sacrificing player. */
    public SacrificePermanentsEffect(DynamicAmount count, PermanentPredicate filter,
            PlayerSubject player, boolean countPerSacrificingPlayer) {
        this(count, filter, player, countPerSacrificingPlayer, false);
    }

    /** Fixed count. */
    public SacrificePermanentsEffect(int count, PermanentPredicate filter, PlayerSubject player) {
        this(new Fixed(count), filter, player, false, false);
    }

    /**
     * What sacrifices {@code candidates}, the permanents the players could sacrifice for this: when a player
     * {@code chooses} among theirs, the choice, all of them before anything happens (CR 101.4), and then the sacrifice of
     * what was chosen; else the sacrifice of all of them. Each is sacrificed by its controller.
     *
     * @param counted how many each player sacrifices, when it isn't counted for each of them
     */
    public List<CardEffect> followingSteps(PermanentSubject candidates, boolean chooses, int counted) {
        if (!chooses) {
            return List.of(new SacrificeSelfEffect(candidates, Subjects.eachPlayer()));
        }
        boolean one = !upToCount && !countPerSacrificingPlayer && counted == 1;
        String what = filter instanceof PermanentIsCreaturePredicate ? "creature" : "permanent";
        String label = one ? "a " + what
                : countPerSacrificingPlayer ? what + "s"
                : !upToCount ? counted + " " + what + "s"
                : counted == Integer.MAX_VALUE ? "any number of " + what + "s" : "up to " + counted + " " + what + "s";
        // Everyone is named: a player with none of the candidates chooses nothing.
        PlayerSubject players = Subjects.eachPlayer();
        ChoosePermanentsEffect choice = upToCount
                ? ChoosePermanentsEffect.eachChoosesUpTo(players, counted, candidates, label)
                : countPerSacrificingPlayer
                ? ChoosePermanentsEffect.eachChooses(players, count, candidates, label).countedForEachChooser()
                : ChoosePermanentsEffect.eachChooses(players, counted, candidates, label);
        return List.of(choice.toSacrifice(),
                new SacrificeSelfEffect(Subjects.thisWay(StepKind.CHOOSE), Subjects.eachPlayer()));
    }

    @Override
    public TargetSpec targetSpec() {
        // Only a declared target player targets; the kept validator enforces the requireTargetPlayer
        // guard the no-op PLAYER category cannot reproduce.
        return player.declaresTarget()
                ? TargetSpec.benign(TargetPredicates.player())
                : TargetSpec.NONE;
    }
}
