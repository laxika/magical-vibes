package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

/**
 * A player looks at the top {@code count} cards of a library, puts any number on the bottom in any order, and puts
 * the rest on top in any order. Amount may be fixed ("scry 2") or dynamic ("scry X, where X is the number of Zombies
 * you control"). {@code player} names whose library it is (the first player it names; the controller's own when it
 * names nobody).
 *
 * <p>{@code decisionMaker} names who makes the choices. By default it is the player whose library it is ("its
 * controller scries 1", "an opponent scries 2", "target player scries", Bumi, King of Three Trials).
 * {@link LibraryDecisionMaker#CONTROLLER} leaves the arrangement to the controller of the spell or ability instead:
 * Ransack looks at a target player's library but the caster arranges it, and {@link #fateseal} arranges an
 * opponent's library (CR 701.29a). When {@code player} names nobody for an untargeted library the controller
 * arranges, nothing happens.
 *
 * @param player whose library; only {@code targetPlayer()} declares a (benign) player target
 */
public record ScryEffect(DynamicAmount count, PlayerSubject player, boolean causesScryTriggers,
                         LibraryDecisionMaker decisionMaker) implements CardEffect {

    public ScryEffect(DynamicAmount count, PlayerSubject player, boolean causesScryTriggers) {
        this(count, player, causesScryTriggers, defaultDecisionMaker(player));
    }

    public ScryEffect(DynamicAmount count, PlayerSubject player) {
        this(count, player, true);
    }

    /** Shares the top/bottom choice for operations such as clash that are not scry events. */
    public ScryEffect(int count, PlayerSubject player, boolean causesScryTriggers) {
        this(new Fixed(count), player, causesScryTriggers);
    }

    public ScryEffect(DynamicAmount count) {
        this(count, Subjects.you());
    }

    public ScryEffect(int count) {
        this(new Fixed(count), Subjects.you());
    }

    public ScryEffect(int count, PlayerSubject player) {
        this(new Fixed(count), player);
    }

    /**
     * "Fateseal N" (CR 701.29a): the controller looks at the top N cards of the library of the opponent
     * {@code opponent} names, then puts any number of them on the bottom of that library in any order and the rest on
     * top in any order. It is no scry, so "whenever you scry" and "whenever an opponent scries" don't trigger.
     *
     * @param opponent the opponent, chosen as it resolves (untargeted): {@code playersThisWay(CHOOSE)} after
     *                 {@link ChoosePlayerEffect#opponent()}
     */
    public static ScryEffect fateseal(DynamicAmount count, PlayerSubject opponent) {
        if (opponent.declaresTarget()) {
            throw new IllegalArgumentException("Fateseal names an opponent, not a target: " + opponent);
        }
        return new ScryEffect(count, opponent, false, LibraryDecisionMaker.CONTROLLER);
    }

    /** "Fateseal N" with a fixed N; see {@link #fateseal(DynamicAmount, PlayerSubject)}. */
    public static ScryEffect fateseal(int count, PlayerSubject opponent) {
        return fateseal(new Fixed(count), opponent);
    }

    private static LibraryDecisionMaker defaultDecisionMaker(PlayerSubject player) {
        return player.declaresTarget()
                ? LibraryDecisionMaker.TARGET_PLAYER
                : LibraryDecisionMaker.LIBRARY_OWNER;
    }

    @Override
    public TargetSpec targetSpec() {
        return player.declaresTarget()
                ? TargetSpec.benign(TargetPredicates.player())
                : TargetSpec.NONE;
    }
}
