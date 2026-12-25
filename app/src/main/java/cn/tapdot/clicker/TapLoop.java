package cn.tapdot.clicker;

// All calls are confined to the main thread. A callback from a previous
// session must never advance a newer session, even after a rapid restart.
final class TapLoop {
    interface Port {
        long now();
        void at(Runnable action, long when);
        void remove(Runnable action);
        boolean send(Runnable completed, Runnable cancelled);
        void changed(int done, boolean running, String reason);
    }
    private final Port port;
    private Plan plan;
    private int done;
    private long serial;
    private boolean active;
    private final Runnable next = this::tap;
    private final Runnable timeout = () -> stop("手势超时，已停止");

    TapLoop(Port port) { this.port = port; }
    boolean running() { return active; }
    void start(Plan p) {
        if (active) return;
        plan = p;
        done = 0;
        active = true;
        port.changed(done, true, null);
        // Allow WindowManager to apply the non-touchable target flag.
        port.at(next, port.now() + 200);
    }

    void stop(String reason) {
        if (!active) return;
        active = false;
        serial++;
        port.remove(next);
        port.remove(timeout);
        port.changed(done, false, reason);
    }

    private void tap() {
        if (!active) return;
        final long token = ++serial;
        final long started = port.now();
        port.at(timeout, started + 3000);
        boolean sent = port.send(() -> {
            if (token != serial || !active) return;
            serial++;
            port.remove(timeout);
            if (++done == plan.total) {
                stop("已完成 " + done + " 次");
                return;
            }
            port.changed(done, true, null);
            // No catch-up bursts and never overlap in-flight gestures.
            port.at(next, Math.max(port.now(), started + plan.ms));
        }, () -> {
            if (token == serial) stop("点击被中断，已停止");
        });
        if (!sent && token == serial) stop("无法发送点击，请检查准星位置和无障碍服务");
    }
}
