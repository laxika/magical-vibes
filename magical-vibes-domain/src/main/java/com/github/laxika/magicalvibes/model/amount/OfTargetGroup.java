package com.github.laxika.magicalvibes.model.amount;

/**
 * {@code amount} read against the target chosen for target group {@code group} instead of the effect's own target:
 * "for each Zombie that player controls", where that player is another instance of "target" than the creature the
 * effect changes (Dark Salvation: {@code PermanentCount(…, CountScope.TARGET_PLAYER)}), and "that permanent's mana
 * value" of a permanent another part of the spell destroyed (Orim's Thunder: {@link TargetManaValue}, as the permanent
 * last existed on the battlefield, CR 608.2h). A target-relative amount reads that group's first target; a target that
 * is illegal as the spell or ability resolves gives no information (CR 608.2b), so the amount reads no target at all.
 * Outside a resolution it reads no target either.
 *
 * @param group  the target group whose target the amount reads
 * @param amount the amount read against it
 */
public record OfTargetGroup(int group, DynamicAmount amount) implements DynamicAmount {

    public OfTargetGroup {
        if (group < 0) {
            throw new IllegalArgumentException("A target group is not negative: " + group);
        }
        if (amount == null) {
            throw new IllegalArgumentException("amount");
        }
    }
}
