package com.itz0cat.schempilot.pathing;

public final class InputOverride {
    private boolean active;
    private boolean forward;
    private boolean backward;
    private boolean left;
    private boolean right;
    private boolean jump;
    private boolean sneak;
    private boolean sprint;

    public void clear() {
        active = false;
        forward = false;
        backward = false;
        left = false;
        right = false;
        jump = false;
        sneak = false;
        sprint = false;
    }

    public void setMove(boolean forward, boolean jump, boolean sprint, boolean sneak) {
        this.active = true;
        this.forward = forward;
        this.backward = false;
        this.left = false;
        this.right = false;
        this.jump = jump;
        this.sprint = sprint;
        this.sneak = sneak;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isForward() {
        return forward;
    }

    public boolean isBackward() {
        return backward;
    }

    public boolean isLeft() {
        return left;
    }

    public boolean isRight() {
        return right;
    }

    public boolean isJump() {
        return jump;
    }

    public boolean isSneak() {
        return sneak;
    }

    public boolean isSprint() {
        return sprint;
    }
}
