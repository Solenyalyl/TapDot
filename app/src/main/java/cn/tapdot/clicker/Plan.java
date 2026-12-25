package cn.tapdot.clicker;

final class Plan {
    final int total, ms;
    Plan(int total, int ms) {
        if (total < 1 || total > 999999) throw new IllegalArgumentException("次数请填 1 至 999999 的整数");
        if (ms < 1 || ms > 3600000) throw new IllegalArgumentException("间隔请填 1 至 3600000 的整数（ms）");
        this.total = total;
        this.ms = ms;
    }

    static Plan parse(String count, String interval) {
        return new Plan(number(count), number(interval));
    }

    private static int number(String s) {
        try { return Integer.parseInt(s.trim()); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("请在两栏都填入有效整数"); }
    }
}
