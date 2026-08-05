@Override
public void tick() {
    super.tick();

    if (level().isClientSide) {
        return;
    }

    ServerLevel level = (ServerLevel) level();

    // If summoned manually, stalk the nearest player.
    ServerPlayer subject = subjectId == null
            ? level.getNearestPlayer(this, 128)
            : level.getServer().getPlayerList().getPlayer(subjectId);

    if (subject == null) {
        getNavigation().stop();
        return;
    }

    if (subject.level() != level) {
        discard();
        return;
    }

    // Remove only if VERY far away.
    if (distanceToSqr(subject) > 256 * 256) {
        discard();
        return;
    }

    boolean observed = ViewUtil.isLookingAt(subject, this);

    if (observed) {
        observedTicks++;
        unobservedTicks = 0;

        // Freeze while being watched.
        getNavigation().stop();
    } else {
        observedTicks = 0;
        unobservedTicks++;

        // Move only when not being watched.
        if (unobservedTicks % 5 == 0) {
            getNavigation().moveTo(subject, 0.8D);
        }

        // Random teleport closer behind the player.
        if (random.nextInt(200) == 0) {

            double angle = subject.getYRot() + 180 + random.nextInt(60) - 30;

            double distance = 18 + random.nextInt(15);

            double x = subject.getX() + Math.cos(Math.toRadians(angle)) * distance;
            double z = subject.getZ() + Math.sin(Math.toRadians(angle)) * distance;

            teleportTo(x, subject.getY(), z);

            level.playSound(
                    null,
                    blockPosition(),
                    ModSounds.SURVEYED.get(),
                    SoundSource.HOSTILE,
                    0.2F,
                    0.5F
            );
        }
    }

    setGlowingTag(revealedTicks > 0);

    if (revealedTicks > 0) {
        revealedTicks--;
    }
}