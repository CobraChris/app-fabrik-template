package com.cobrachris.fahrcockpit;

/** Pure layout rules: the compact rail is a fixed touch-friendly width. */
final class CockpitCollapseRules {
    static final int RAIL_DP = 56;
    private CockpitCollapseRules() {}
    static String arrow(boolean paneLeft, boolean collapsed) {
        return paneLeft != collapsed ? "‹" : "›";
    }
}
