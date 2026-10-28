package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Client-only TrackingTip close choreography; arrival itself remains server-authoritative. */
public final class Jx3GuideTimeline {
    public static final double COMPLETE_HOLD_MILLIS = 1800;
    private final long started;
    private long stopped;
    private boolean closing, complete;

    public Jx3GuideTimeline(long now) { started = now; }
    public void stop(long now, boolean arrived) {
        if (closing) return;
        stopped = now; closing = true; complete = arrived;
    }
    public boolean closing() { return closing; }
    public boolean complete() { return complete; }
    public double age(long now) { return Math.max(0, (now - started) / 1_000_000d); }
    public double exitAge(long now) {
        return closing ? (now - stopped) / 1_000_000d - (complete ? COMPLETE_HOLD_MILLIS : 0) : -1;
    }
    public boolean finished(long now, Jx3Tween tween) { return closing && exitAge(now) >= tween.duration("Wnd_Track_Out"); }
    public double opacity(long now, Jx3Tween tween) {
        return tween.sample("Handle_TrackTarget_In", age(now)).alpha()
                * (exitAge(now) < 0 ? 1 : tween.sample("Wnd_Track_Out", exitAge(now)).alpha());
    }
}
